<div align="center">

# Ultimate Tic-Tac-Toe

**Tic-tac-toe where every square is another game of tic-tac-toe.**<br>
A desktop game in pure Java, with a computer opponent powered by Monte Carlo Tree Search.

[![CI](https://github.com/amitsaxena-softdev/Ultimate-Tik-Tac-Toe/actions/workflows/ci.yml/badge.svg)](https://github.com/amitsaxena-softdev/Ultimate-Tik-Tac-Toe/actions/workflows/ci.yml)
![Java 17+](https://img.shields.io/badge/Java-17%2B-007396)
![Runtime dependencies: none](https://img.shields.io/badge/runtime%20dependencies-none-brightgreen)
[![License: MIT](https://img.shields.io/badge/license-MIT-blue)](LICENSE)

<img src="docs/demo.gif" alt="Two computer players play a full game; X wins with a diagonal of boards" width="600">

</div>

## Play it

You only need **Java 17 or newer** ([download](https://adoptium.net) · macOS: `brew install --cask temurin`).

**Download:** grab `ultimate-tic-tac-toe-<version>.jar` from the [latest release](../../releases/latest), then double-click it or run:

```bash
java -jar ultimate-tic-tac-toe-1.0.0.jar
```

**From source:**

```bash
git clone https://github.com/amitsaxena-softdev/Ultimate-Tik-Tac-Toe.git
cd Ultimate-Tik-Tac-Toe
./gradlew run          # Windows: gradlew.bat run
```

The Gradle wrapper downloads everything else on first run.

## Features

- **Play the computer** as X or O, play a friend on the same screen, or watch two computers play.
- **Three difficulty levels**, all backed by Monte Carlo Tree Search.
- **Always clear what to do:** playable boards are highlighted, your move is previewed under the cursor, the last move is marked and the winning line is struck through.
- **Responsive and resizable:** the computer thinks in the background, and the board is drawn with vector graphics that stay sharp at any size.
- **Tiny:** one 40 KB JAR with no dependencies.

<p align="center"><img src="docs/screenshot.png" alt="A game in progress against the computer: the board the player must use is highlighted in blue" width="560"></p>

## How to play

The big board is a 3×3 grid of small tic-tac-toe boards.

1. **X starts** and may play anywhere.
2. **Your move picks your opponent's board.** If you play the top-right cell of any small board, your opponent must play next in the top-right board.
3. If that board is already won or full, they may play in **any** open board.
4. Three in a row wins a small board. **Three won boards in a row wins the game.** If every board is decided and nobody has a line, it's a draw.

The second rule is what makes it interesting: every move is also a decision about where your opponent gets to play.

## How it works

```mermaid
flowchart LR
    subgraph ui["uttt.ui (Swing)"]
        GamePanel --> BoardView --> BoardGeometry
    end
    subgraph ai["uttt.ai"]
        MctsAgent
    end
    subgraph engine["uttt.engine (pure Java)"]
        Game
    end
    GamePanel -- "copy of the game" --> MctsAgent
    GamePanel --> Game
    BoardView -. reads .-> Game
    MctsAgent --> Game
```

Dependencies point one way: **ui → ai → engine**. The engine knows nothing about Swing or the AI, so it can be tested on its own, and the AI can work on copies of the game.

| Package       | Responsibility |
|---------------|----------------|
| `uttt.engine` | Rules and state. `Game` validates moves, tracks which board must be played next and detects wins and draws. |
| `uttt.ai`     | `MctsAgent` (Monte Carlo Tree Search) and the difficulty levels. |
| `uttt.ui`     | The window, the board drawing, the turn flow and running the computer's turn in the background. |

### Design decisions

- **Bitboards for speed.** Each small board is two 9-bit integers, one per player. Checking for three in a row is a single lookup in a precomputed 512-entry table, and the same table works for the big board. Copying a game is a few small array copies, so the engine plays **~190,000 complete random games per second** on a laptop.
- **Monte Carlo Tree Search instead of hand-written rules.** For each candidate move, the AI plays thousands of random games to the end and favours moves that win more often. The UCT formula balances trying promising moves against exploring rarely tried ones. Difficulty is simply the search budget: Easy runs 100 iterations, Medium 5,000, and Hard as many as fit in 1.5 seconds (about 250,000 on a laptop).
- **A UI that never freezes.** The search runs in a `SwingWorker` on a *copy* of the game, so no game state is shared between threads. Starting a new game interrupts the search, which the AI checks for, and ignores any late result, so an old move can never land on a new board.
- **Testable UI code.** Mapping a click to a cell lives in `BoardGeometry`, which has no Swing dependency. Drawing and turn flow are tested off-screen, including on CI.

### Tests

```bash
./gradlew test    # 70 tests in a few seconds; coverage: build/reports/jacoco/test/html/index.html
```

| Area | What is covered | Line coverage |
|------|-----------------|---------------|
| Engine | Every rule; all 8 winning lines at both board levels (parameterized); draws; illegal moves; 1,000 random games checked for consistency | 99% |
| AI | Always plays legal moves, takes a win, avoids handing the opponent a win, beats random play, respects time limits and interruption, reports search progress, plays reproducibly with a seeded random source | 100% |
| UI | Click-to-cell mapping, drawing, and the real panel driven through the Swing event thread: computer replies, illegal clicks, cancellation | 79% |

Test positions are written as readable grids:

```java
Game game = Game.fromGrid("""
        O O O | . . . | X X X
        . . . | . . . | . . .
        . . . | . . . | . . .
        ------+-------+------
        . . . | X X X | . . .
        . . . | . . . | . . .
        . . . | . . . | . . .
        ------+-------+------
        X X X | . . . | . . .
        . . . | . . . | . . .
        . . . | . . . | . . .
        """, Player.O);

assertEquals(Status.X_WON, game.status());
assertEquals(List.of(2, 4, 6), game.winningLine());
```

**CI** builds and tests every push and pull request on Java 17, 21 and 25. Pushing a tag such as `v1.0.0` builds the JAR and publishes it as a GitHub release.

## Project structure

```
src/main/java/uttt
├── Main.java                entry point
├── engine/                  rules and state: no UI, no AI
│   ├── Game.java            board state, move validation, win and draw detection
│   ├── Lines.java           three-in-a-row lookup table
│   ├── Move.java            immutable (board, cell) record
│   ├── Player.java
│   └── Status.java
├── ai/
│   ├── Agent.java           interface for computer players
│   ├── MctsAgent.java       Monte Carlo Tree Search (UCT)
│   ├── RandomAgent.java     baseline opponent for tests
│   └── Difficulty.java      Easy / Medium / Hard search budgets
└── ui/
    ├── GameWindow.java      application window
    ├── GamePanel.java       controls, status line and turn flow
    ├── BoardView.java       custom-drawn board
    ├── BoardGeometry.java   layout and click-to-cell mapping
    └── Mode.java, Theme.java, AppIcon.java
```

## License

[MIT](LICENSE)
