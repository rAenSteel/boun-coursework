# Flappy Bird in Qt

CMPE 230 Systems Programming course project (Assignment 3), Fall 2026. A Flappy Bird-style side-scrolling game in C++17 and Qt 6 Widgets: the player keeps a bird in the air and flies it through the gaps between pipes. It is built only on `QWidget`, `QTimer`, `QPainter` and signals/slots.

![Gameplay screenshot](docs/screenshot.png)

## Controls

| Input | Action |
| --- | --- |
| Space, Up Arrow, W, left click | Flap; the first flap also starts the game |
| P | Pause and resume |
| R | Restart, from any state |

## How it works

- **One timer, one connection.** A single `QTimer` (16 ms, 62.5 ticks per second) is connected to `onTick()` once, in the constructor. Pause and restart only change the game state, so the game cannot speed up after a restart.
- **Fixed-step physics.** One tick is one physics step, and the constants are per step (gravity 0.6 px/step², flap −11 px/step). Nothing is multiplied by wall-clock time, so a pause cannot leak time into the game.
- **State machine.** The states are Ready, Playing, Paused and GameOver. `onTick()` returns at once in Paused and GameOver, and `paintEvent()` only draws the current state.
- **Collisions.** The bird's hitbox is 4 px smaller than the sprite on each side. Touching an edge counts as a hit, so the code uses its own `<=` test instead of `QRectF::intersects()`, which ignores shared edges.
- **Scoring.** A pipe pair scores once, when its right edge is strictly behind the bird's hitbox. Collisions are checked first, so passing a pair and crashing in the same step gives no point.
- **Pipes and scrolling.** Pairs spawn 230–300 px apart, with a random gap center that keeps at least 60 px of each pipe visible. The background (1.5 px/step) and the ground (4.5 px/step) are drawn as two copies at whole-pixel offsets, so no seam appears between them.

## Build and run

```
cmake -S . -B build
cmake --build build
./build/flappybird
```

Needs a C++17 compiler and Qt 6.3 or newer.

## Files

| File | Role |
| --- | --- |
| `src/main.cpp` | Creates the application and the window |
| `src/mainwindow.h/.cpp` | Fixed-size window that holds only the game canvas |
| `src/gamewidget.h/.cpp` | Game state, game loop, physics, collisions, scoring, input and drawing |
| `src/pipepair.h` | One top and bottom pipe pair and its hitboxes |
| `src/constants.h` | All tunable values, with compile-time checks |
| `resources.qrc`, `assets/` | Sprites from the course's starter project, compiled into the executable |
| `scripts/verify_build.sh` | Runs the two build commands |
