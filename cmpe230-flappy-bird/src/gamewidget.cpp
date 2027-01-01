#include "gamewidget.h"

#include <QColor>
#include <QFont>
#include <QKeyEvent>
#include <QMouseEvent>
#include <QPainter>
#include <QRandomGenerator>
#include <QTimer>
#include <QtGlobal>

namespace {

// Like QRectF::intersects(), but rectangles that only share an edge also count.
// The PDF says a collision happens when the bird "touches" a pipe or the ground.
bool touches(const QRectF &a, const QRectF &b)
{
    return a.left() <= b.right() && b.left() <= a.right()
        && a.top() <= b.bottom() && b.top() <= a.bottom();
}

} // namespace

GameWidget::GameWidget(QWidget *parent)
    : QWidget(parent)
{
    // Images come from resources.qrc, so they are built into the executable.
    background.load(":/assets/background.png");
    ground.load(":/assets/ground.png");
    topPipe.load(":/assets/toppipe.png");
    bottomPipe.load(":/assets/bottompipe.png");
    birdFrames[0].load(":/assets/bird1.png");
    birdFrames[1].load(":/assets/bird2.png");
    birdFrames[2].load(":/assets/bird3.png");
    scoreTable.load(":/assets/scoretable.png");
    bronzeMedal.load(":/assets/bronze.png");
    silverMedal.load(":/assets/silver.png");
    goldMedal.load(":/assets/gold.png");

    setFixedSize(Config::WINDOW_WIDTH, Config::WINDOW_HEIGHT);
    setFocusPolicy(Qt::StrongFocus);

    // One timer and one connection for the whole program.
    // Restart only resets data, so the game can never speed up after R.
    timer = new QTimer(this);
    timer->setTimerType(Qt::PreciseTimer);
    timer->setInterval(Config::TICK_MS);
    connect(timer, &QTimer::timeout, this, &GameWidget::onTick);
    timer->start();

    resetGame();
}

// ---------------------------------------------------------------- input

void GameWidget::keyPressEvent(QKeyEvent *event)
{
    // Holding a key sends repeated presses. Only the real press counts,
    // otherwise holding P would pause and resume again and again.
    if (event->isAutoRepeat()) {
        return;
    }

    switch (event->key()) {
    case Qt::Key_Space:
    case Qt::Key_Up:
    case Qt::Key_W:
        flap();
        break;
    case Qt::Key_P:
        togglePause();
        break;
    case Qt::Key_R:
        resetGame();
        break;
    default:
        QWidget::keyPressEvent(event);
        break;
    }
}

void GameWidget::mousePressEvent(QMouseEvent *event)
{
    if (event->button() == Qt::LeftButton) {
        flap();
    } else {
        QWidget::mousePressEvent(event);
    }
}

void GameWidget::flap()
{
    if (state == GameState::Ready) {
        state = GameState::Playing; // the first flap also starts the game
    } else if (state != GameState::Playing) {
        return; // paused or game over: ignore it, it is not saved for later
    }

    // Set, not add: two flaps before the next tick give the same jump as one.
    birdVelocity = Config::FLAP_VELOCITY;
    update();
}

void GameWidget::togglePause()
{
    if (state == GameState::Playing) {
        state = GameState::Paused;
    } else if (state == GameState::Paused) {
        state = GameState::Playing;
    } else {
        return; // nothing to pause in Ready or GameOver
    }
    update();
}

void GameWidget::resetGame()
{
    state = GameState::Ready;
    birdY = Config::BIRD_START_Y;
    birdVelocity = 0.0;
    wingFrame = 0;
    wingTimeMs = 0;
    bgOffset = 0.0;
    groundOffset = 0.0;
    pipes.clear();
    distanceSinceSpawn = 0.0;
    nextSpawnDistance = randomSpacing();
    score = 0;
    // bestScore is not touched: it is the best of the whole session.
    update();
}

// ---------------------------------------------------------------- game loop

void GameWidget::onTick()
{
    // Paused and GameOver freeze everything. Time is counted in ticks, not with
    // a clock, so the time spent here is never added to the game afterwards.
    if (state == GameState::Paused || state == GameState::GameOver) {
        return;
    }

    advanceWingAnimation(); // wings also move on the Get Ready screen

    if (state == GameState::Playing) {
        updateBird();
        scrollWorld();
        // Collision is checked first: a pair passed in the same step as a crash
        // does not give a point.
        if (hitsObstacle()) {
            endGame();
        } else {
            updateScore();
        }
    }

    update(); // ask Qt to repaint; paintEvent() only draws
}

void GameWidget::advanceWingAnimation()
{
    // 100 ms is not a multiple of 16 ms. Keeping the remainder makes the
    // frame change every 6 or 7 ticks, which is 100 ms on average.
    wingTimeMs += Config::TICK_MS;
    if (wingTimeMs >= Config::FLAP_FRAME_MS) {
        wingTimeMs -= Config::FLAP_FRAME_MS;
        wingFrame = (wingFrame + 1) % Config::BIRD_FRAME_COUNT;
    }
}

void GameWidget::updateBird()
{
    // One tick is one step, and the constants are already per step.
    birdVelocity += Config::GRAVITY;
    birdY += birdVelocity;

    // The ceiling is not a collision: keep the sprite on screen.
    const double topLimit = Config::BIRD_HEIGHT / 2.0;
    if (birdY < topLimit) {
        birdY = topLimit;
        // Drop the leftover upward speed, otherwise the bird would stay
        // stuck to the ceiling until gravity cancels it.
        if (birdVelocity < 0.0) {
            birdVelocity = 0.0;
        }
    }
}

void GameWidget::scrollWorld()
{
    // Offsets wrap at the image width, so the copies drawn side by side repeat.
    bgOffset += Config::BG_SCROLL_SPEED;
    if (bgOffset >= background.width()) {
        bgOffset -= background.width();
    }
    groundOffset += Config::PIPE_SCROLL_SPEED; // ground moves with the pipes
    if (groundOffset >= ground.width()) {
        groundOffset -= ground.width();
    }

    for (PipePair &pipe : pipes) {
        pipe.x -= Config::PIPE_SCROLL_SPEED;
    }
    // Pipes are kept left to right, so only the first ones can be off screen.
    while (!pipes.isEmpty() && pipes.first().right() <= 0.0) {
        pipes.removeFirst();
    }

    distanceSinceSpawn += Config::PIPE_SCROLL_SPEED;
    if (distanceSinceSpawn >= nextSpawnDistance) {
        spawnPipePair();
        distanceSinceSpawn = 0.0;
        nextSpawnDistance = randomSpacing();
    }
}

void GameWidget::spawnPipePair()
{
    // Each pipe keeps at least PIPE_MIN_LENGTH on screen, so the gap never
    // goes off the top or into the ground. The gap height itself never changes.
    const int minCenter = Config::PIPE_MIN_LENGTH + Config::PIPE_GAP / 2;
    const int maxCenter = Config::GROUND_Y - Config::PIPE_MIN_LENGTH - Config::PIPE_GAP / 2;

    PipePair pipe;
    pipe.x = Config::WINDOW_WIDTH; // just outside the right edge
    pipe.gapCenterY = QRandomGenerator::global()->bounded(minCenter, maxCenter + 1);
    pipe.scored = false;
    pipes.append(pipe);
}

bool GameWidget::hitsObstacle() const
{
    const QRectF bird = birdHitbox();
    if (bird.bottom() >= Config::GROUND_Y) {
        return true;
    }
    for (const PipePair &pipe : pipes) {
        if (touches(bird, pipe.topRect()) || touches(bird, pipe.bottomRect())) {
            return true;
        }
    }
    return false;
}

void GameWidget::endGame()
{
    state = GameState::GameOver;

    // A fast fall can move the bird a few pixels into the ground in the last
    // step. Put it back on the grass so it does not look sunk in.
    const double lowestY = Config::GROUND_Y - birdHitbox().height() / 2.0;
    if (birdY > lowestY) {
        birdY = lowestY;
    }
}

void GameWidget::updateScore()
{
    const double birdLeft = birdHitbox().left();
    for (PipePair &pipe : pipes) {
        // A pair counts once its right edge is completely behind the bird.
        // Strict "<": at equality the edges still touch, which is a hit.
        // The scored flag makes sure each pair counts only once.
        if (!pipe.scored && pipe.right() < birdLeft) {
            pipe.scored = true;
            ++score;
            if (score > bestScore) {
                bestScore = score;
            }
        }
    }
}

// ---------------------------------------------------------------- helpers

QRectF GameWidget::birdHitbox() const
{
    // Smaller than the sprite because its corners are transparent.
    // It does not rotate: the tilt is only visual and turns around the center.
    const double w = Config::BIRD_WIDTH - 2 * Config::BIRD_HITBOX_MARGIN;
    const double h = Config::BIRD_HEIGHT - 2 * Config::BIRD_HITBOX_MARGIN;
    return QRectF(Config::BIRD_X - w / 2.0, birdY - h / 2.0, w, h);
}

double GameWidget::birdAngle() const
{
    // Proportional to the vertical speed. A fresh flap (-11) gives exactly
    // -20 degrees; positive angles turn clockwise, so the beak points down.
    const double degreesPerSpeed = Config::MAX_TILT_DEG / -Config::FLAP_VELOCITY;
    return qBound(-Config::MAX_TILT_DEG, birdVelocity * degreesPerSpeed, Config::MAX_TILT_DEG);
}

const QPixmap *GameWidget::medalFor(int value) const
{
    if (value >= Config::GOLD_THRESHOLD) {
        return &goldMedal;
    }
    if (value >= Config::SILVER_THRESHOLD) {
        return &silverMedal;
    }
    if (value >= Config::BRONZE_THRESHOLD) {
        return &bronzeMedal;
    }
    return nullptr; // below bronze: the slot stays empty
}

int GameWidget::randomSpacing() const
{
    // bounded(a, b) returns a value in [a, b)
    return QRandomGenerator::global()->bounded(Config::PIPE_SPACING_MIN,
                                               Config::PIPE_SPACING_MAX + 1);
}

// ---------------------------------------------------------------- drawing

void GameWidget::paintEvent(QPaintEvent *event)
{
    Q_UNUSED(event);
    QPainter painter(this);

    // Back to front. This function only reads the state.
    drawBackground(painter);
    drawPipes(painter);
    drawGround(painter);
    drawBird(painter);

    if (state != GameState::Playing) {
        painter.fillRect(rect(), QColor(0, 0, 0, 90)); // dim the scene behind the texts
    }
    if (state == GameState::Playing || state == GameState::Paused) {
        drawScore(painter);
    } else if (state == GameState::GameOver) {
        drawScoreTable(painter);
    }
    drawStatusText(painter); // always last, so nothing can cover it
}

void GameWidget::drawBackground(QPainter &painter)
{
    // Two copies side by side fill the window because the image is as wide
    // as the window. Flooring to whole pixels moves both copies together,
    // so no 1 px seam can appear between them.
    const int x = -static_cast<int>(bgOffset);
    painter.drawPixmap(x, 0, background);
    painter.drawPixmap(x + background.width(), 0, background);
}

void GameWidget::drawPipes(QPainter &painter)
{
    for (const PipePair &pipe : pipes) {
        // The top sprite hangs down to the gap, the bottom one starts at the gap.
        // The bottom sprite is longer than needed; the ground covers its end.
        painter.drawPixmap(QPointF(pipe.x, pipe.gapTop() - topPipe.height()), topPipe);
        painter.drawPixmap(QPointF(pipe.x, pipe.gapBottom()), bottomPipe);
    }
}

void GameWidget::drawGround(QPainter &painter)
{
    // Same idea as the background; ground.png is wider than the window.
    const int x = -static_cast<int>(groundOffset);
    painter.drawPixmap(x, Config::GROUND_Y, ground);
    painter.drawPixmap(x + ground.width(), Config::GROUND_Y, ground);
}

void GameWidget::drawBird(QPainter &painter)
{
    // save/restore keeps the rotation away from everything drawn later.
    painter.save();
    painter.setRenderHint(QPainter::SmoothPixmapTransform);
    painter.translate(Config::BIRD_X, birdY); // origin = bird center
    painter.rotate(birdAngle());
    const QPixmap &frame = birdFrames[wingFrame];
    painter.drawPixmap(QPointF(-frame.width() / 2.0, -frame.height() / 2.0), frame);
    painter.restore();
}

void GameWidget::drawScore(QPainter &painter)
{
    drawShadowText(painter, QRect(0, 30, width(), 64), QString::number(score), 52);
}

void GameWidget::drawScoreTable(QPainter &painter)
{
    // Positions inside scoretable.png (344 x 176): the medal circle starts
    // at (39, 64), and the SCORE / BEST labels end at x = 310.
    const int tableX = (width() - scoreTable.width()) / 2;
    const int tableY = 290;
    painter.drawPixmap(tableX, tableY, scoreTable);

    if (const QPixmap *medal = medalFor(score)) {
        painter.drawPixmap(tableX + 39, tableY + 65, *medal);
    }

    QFont font = painter.font();
    font.setPixelSize(28);
    font.setBold(true);
    painter.setFont(font);
    painter.setPen(QColor(83, 56, 71)); // dark brown of the table border
    const int flags = Qt::AlignRight | Qt::AlignVCenter;
    painter.drawText(QRect(tableX + 200, tableY + 46, 110, 36), flags, QString::number(score));
    painter.drawText(QRect(tableX + 200, tableY + 112, 110, 36), flags, QString::number(bestScore));
}

void GameWidget::drawStatusText(QPainter &painter)
{
    const int w = width();
    switch (state) {
    case GameState::Ready:
        drawShadowText(painter, QRect(0, 350, w, 60), "Get Ready!", 44);
        drawShadowText(painter, QRect(0, 415, w, 26), "Press Space, W, Up or Click to Flap", 16);
        drawShadowText(painter, QRect(0, 441, w, 26), "P: Pause     R: Restart", 16);
        break;
    case GameState::Paused:
        drawShadowText(painter, QRect(0, 330, w, 60), "Paused", 48);
        drawShadowText(painter, QRect(0, 395, w, 26), "Press P to Resume", 18);
        drawShadowText(painter, QRect(0, 423, w, 26), "Press R to Restart", 18);
        break;
    case GameState::GameOver:
        drawShadowText(painter, QRect(0, 222, w, 62), "Game Over", 50);
        drawShadowText(painter, QRect(0, 484, w, 28), "Press R to Restart", 20);
        break;
    case GameState::Playing:
        break; // only the score, drawn by drawScore()
    }
}

void GameWidget::drawShadowText(QPainter &painter, const QRect &area, const QString &text,
                                int pixelSize)
{
    QFont font = painter.font();
    font.setPixelSize(pixelSize);
    font.setBold(true);
    painter.setFont(font);

    // A dark copy 2 px lower right, then white text: readable on sky and pipes.
    painter.setPen(QColor(0, 0, 0, 170));
    painter.drawText(area.translated(2, 2), Qt::AlignCenter, text);
    painter.setPen(Qt::white);
    painter.drawText(area, Qt::AlignCenter, text);
}
