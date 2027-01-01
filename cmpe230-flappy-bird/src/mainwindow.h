#pragma once

#include <QWidget>

// The top-level window. It only holds the game canvas, with no extra panels.
class MainWindow : public QWidget
{
public:
    explicit MainWindow(QWidget *parent = nullptr);
};
