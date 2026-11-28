package uttt.engine;

/**
 * A move: one cell on one of the nine small boards.
 *
 * <p>Boards and cells are both numbered 0–8 in row-major order:
 *
 * <pre>
 *   0 | 1 | 2
 *  ---+---+---
 *   3 | 4 | 5
 *  ---+---+---
 *   6 | 7 | 8
 * </pre>
 *
 * The cell index of a move is also the board the opponent is sent to next.
 */
public record Move(int board, int cell) {

    private static final Move[] ALL = new Move[81];

    static {
        for (int i = 0; i < ALL.length; i++) {
            ALL[i] = new Move(i / 9, i % 9);
        }
    }

    public Move {
        requireIndex(board, "board");
        requireIndex(cell, "cell");
    }

    /** Returns the (cached) move for the given board and cell. */
    public static Move of(int board, int cell) {
        requireIndex(board, "board");
        requireIndex(cell, "cell");
        return ALL[board * 9 + cell];
    }

    /** Returns the move at a row and column of the full 9×9 grid (both 0–8). */
    public static Move at(int row, int column) {
        requireIndex(row, "row");
        requireIndex(column, "column");
        return of((row / 3) * 3 + column / 3, (row % 3) * 3 + column % 3);
    }

    /** Row of this move on the full 9×9 grid. */
    public int row() {
        return (board / 3) * 3 + cell / 3;
    }

    /** Column of this move on the full 9×9 grid. */
    public int column() {
        return (board % 3) * 3 + cell % 3;
    }

    static void requireIndex(int index, String name) {
        if (index < 0 || index > 8) {
            throw new IllegalArgumentException(name + " must be between 0 and 8, got " + index);
        }
    }
}
