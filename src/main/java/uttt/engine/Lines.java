package uttt.engine;

/**
 * Three-in-a-row detection on a 3×3 grid stored as a 9-bit mask (bit {@code i} = square {@code i}).
 *
 * <p>The same table serves both levels of the game: the cells of a small board and the nine
 * boards of the big board.
 */
final class Lines {

    /** All squares occupied. */
    static final int FULL = 0b111_111_111;

    /** The eight winning lines: three rows, three columns, two diagonals. */
    static final int[] ALL = {
        0b000_000_111, 0b000_111_000, 0b111_000_000, // rows
        0b001_001_001, 0b010_010_010, 0b100_100_100, // columns
        0b100_010_001, 0b001_010_100, // diagonals
    };

    /** {@code WINNING[mask]} is true when {@code mask} contains a complete line. */
    private static final boolean[] WINNING = new boolean[1 << 9];

    static {
        for (int mask = 0; mask < WINNING.length; mask++) {
            for (int line : ALL) {
                if ((mask & line) == line) {
                    WINNING[mask] = true;
                    break;
                }
            }
        }
    }

    private Lines() {}

    static boolean hasLine(int mask) {
        return WINNING[mask];
    }

    /** Returns the first complete line contained in {@code mask}, or 0 if there is none. */
    static int lineIn(int mask) {
        for (int line : ALL) {
            if ((mask & line) == line) {
                return line;
            }
        }
        return 0;
    }
}
