#pragma once

// All tunable game values live here.
// Speeds are in pixels per physics step and gravity in pixels per step^2.
// One timer tick is one physics step, so these values are used as they are
// (they are never multiplied by a time in seconds).

namespace Config {

// Window = size of background.png, so one background copy fills the canvas.
constexpr int WINDOW_WIDTH = 435;
constexpr int WINDOW_HEIGHT = 778;

// Top edge of the ground strip (778 - 169, the height of ground.png).
constexpr int GROUND_Y = 609;

// Game loop: 16 ms is the closest whole-millisecond interval to 60 Hz (62.5 Hz).
constexpr int TICK_MS = 16;

// Physics (PDF section 2.5)
constexpr double GRAVITY = 0.6;           // px / step^2
constexpr double FLAP_VELOCITY = -11.0;   // px / step, negative = up

// Pipes (PDF section 2.5)
constexpr int PIPE_GAP = 210;             // px, height of the opening
constexpr double PIPE_SCROLL_SPEED = 4.5; // px / step, ground uses it too
constexpr int PIPE_WIDTH = 79;            // width of toppipe.png / bottompipe.png
constexpr int TOP_PIPE_HEIGHT = 411;      // height of toppipe.png
constexpr int BOTTOM_PIPE_HEIGHT = 370;   // height of bottompipe.png
constexpr int PIPE_MIN_LENGTH = 60;       // shortest visible piece of each pipe
constexpr int PIPE_SPACING_MIN = 230;     // left edge to left edge, px
constexpr int PIPE_SPACING_MAX = 300;

// Background (PDF section 2.5)
constexpr double BG_SCROLL_SPEED = 1.5;   // px / step

// Bird
constexpr int BIRD_X = 140;               // fixed x of the bird's center
constexpr double BIRD_START_Y = 300.0;    // y of the bird's center at start
constexpr int BIRD_WIDTH = 53;            // size of bird1.png .. bird3.png
constexpr int BIRD_HEIGHT = 38;
constexpr int BIRD_HITBOX_MARGIN = 4;     // hitbox is this much smaller on each side
constexpr int BIRD_FRAME_COUNT = 3;
constexpr int FLAP_FRAME_MS = 100;        // t_flap: time per wing frame
constexpr double MAX_TILT_DEG = 20.0;

// Medal thresholds (PDF section 2.5)
constexpr int BRONZE_THRESHOLD = 5;
constexpr int SILVER_THRESHOLD = 15;
constexpr int GOLD_THRESHOLD = 30;

// Rules from the PDF, checked by the compiler.
static_assert(BG_SCROLL_SPEED < PIPE_SCROLL_SPEED, "background must be slower than pipes");
static_assert(BRONZE_THRESHOLD < SILVER_THRESHOLD && SILVER_THRESHOLD < GOLD_THRESHOLD,
              "medal thresholds must be ascending");
static_assert(FLAP_VELOCITY < 0, "a flap must push the bird up");

// The gap must fit above the ground with a visible piece of pipe on both sides,
// and the sprites must be long enough to reach the screen top / the ground.
static_assert(PIPE_GAP % 2 == 0, "keep the gap even so its center is a whole pixel");
static_assert(GROUND_Y - 2 * PIPE_MIN_LENGTH - PIPE_GAP > 0, "gap does not fit");
static_assert(GROUND_Y - PIPE_MIN_LENGTH - PIPE_GAP <= TOP_PIPE_HEIGHT, "top pipe too short");
static_assert(GROUND_Y - PIPE_MIN_LENGTH - PIPE_GAP <= BOTTOM_PIPE_HEIGHT, "bottom pipe too short");
static_assert(PIPE_SPACING_MIN > PIPE_WIDTH && PIPE_SPACING_MIN <= PIPE_SPACING_MAX,
              "bad pipe spacing");

} // namespace Config
