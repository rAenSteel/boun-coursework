#pragma once

#include <QRectF>

#include "constants.h"

// One top pipe and one bottom pipe that move together.
struct PipePair
{
    double x = 0.0;          // left edge of both pipes
    double gapCenterY = 0.0; // vertical middle of the opening
    bool scored = false;     // true once this pair has given its point

    double gapTop() const { return gapCenterY - Config::PIPE_GAP / 2.0; }
    double gapBottom() const { return gapCenterY + Config::PIPE_GAP / 2.0; }
    double right() const { return x + Config::PIPE_WIDTH; }

    // Hitboxes use the full sprite width (the cap is the widest part).
    // The top one starts at y = 0 because the bird can never go above the screen.
    QRectF topRect() const { return QRectF(x, 0.0, Config::PIPE_WIDTH, gapTop()); }
    QRectF bottomRect() const
    {
        return QRectF(x, gapBottom(), Config::PIPE_WIDTH, Config::GROUND_Y - gapBottom());
    }
};
