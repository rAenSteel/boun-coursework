#pragma once

#include <QPixmap>
#include <QRectF>
#include <QVector>
#include <QWidget>

#include "constants.h"
#include "pipepair.h"

class QKeyEvent;
class QMouseEvent;
class QPaintEvent;
class QPainter;
class QTimer;

enum class GameState { Ready, Playing, Paused, GameOver };

// The whole game: state, physics, pipes, score, input and drawing.
class GameWidget : public QWidget
{
    Q_OBJECT

public:
    explicit GameWidget(QWidget *parent = nullptr);

protected:
    void paintEvent(QPaintEvent *event) override;
    void keyPressEvent(QKeyEvent *event) override;
    void mousePressEvent(QMouseEvent *event) override;

private slots:
    void onTick();

private:
    // input actions
    void flap();
    void togglePause();
    void resetGame();

    // one physics step, called from onTick()
    void advanceWingAnimation();
    void updateBird();
    void scrollWorld();
    void spawnPipePair();
    bool hitsObstacle() const;
    void endGame();
    void updateScore();

    // helpers
    QRectF birdHitbox() const;
    double birdAngle() const;
    const QPixmap *medalFor(int value) const;
    int randomSpacing() const;

    // drawing, in the order paintEvent() calls them
    void drawBackground(QPainter &painter);
    void drawPipes(QPainter &painter);
    void drawGround(QPainter &painter);
    void drawBird(QPainter &painter);
    void drawScore(QPainter &painter);
    void drawScoreTable(QPainter &painter);
    void drawStatusText(QPainter &painter);
    void drawShadowText(QPainter &painter, const QRect &area, const QString &text, int pixelSize);

    QTimer *timer = nullptr;
    GameState state = GameState::Ready;

    // bird (x is fixed at Config::BIRD_X)
    double birdY = Config::BIRD_START_Y;  // center y
    double birdVelocity = 0.0;            // px / step, + is down
    int wingFrame = 0;
    int wingTimeMs = 0;                   // game time since the last frame change

    // scrolling
    double bgOffset = 0.0;
    double groundOffset = 0.0;
    QVector<PipePair> pipes;              // ordered left to right
    double distanceSinceSpawn = 0.0;
    int nextSpawnDistance = Config::PIPE_SPACING_MIN;

    int score = 0;
    int bestScore = 0;                    // kept for the whole session

    QPixmap background;
    QPixmap ground;
    QPixmap topPipe;
    QPixmap bottomPipe;
    QPixmap birdFrames[Config::BIRD_FRAME_COUNT];
    QPixmap scoreTable;
    QPixmap bronzeMedal;
    QPixmap silverMedal;
    QPixmap goldMedal;
};
