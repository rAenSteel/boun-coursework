#include "mainwindow.h"

#include "gamewidget.h"

MainWindow::MainWindow(QWidget *parent)
    : QWidget(parent)
{
    setWindowTitle("Flappy Bird");

    // The game canvas has a fixed size; the window takes exactly that size
    // and cannot be resized.
    auto *game = new GameWidget(this);
    setFixedSize(game->size());

    // Keyboard focus always goes to the game.
    setFocusProxy(game);
    game->setFocus();
}
