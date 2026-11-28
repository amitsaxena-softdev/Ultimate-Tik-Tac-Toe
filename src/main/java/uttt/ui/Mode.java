package uttt.ui;

import uttt.engine.Player;

/** Who controls each side. */
enum Mode {
    HUMAN_VS_COMPUTER("You (X) vs computer", false, true),
    COMPUTER_VS_HUMAN("Computer vs you (O)", true, false),
    HUMAN_VS_HUMAN("Two players", false, false),
    COMPUTER_VS_COMPUTER("Computer vs computer", true, true);

    private final String label;
    private final boolean computerPlaysX;
    private final boolean computerPlaysO;

    Mode(String label, boolean computerPlaysX, boolean computerPlaysO) {
        this.label = label;
        this.computerPlaysX = computerPlaysX;
        this.computerPlaysO = computerPlaysO;
    }

    boolean isComputer(Player player) {
        return player == Player.X ? computerPlaysX : computerPlaysO;
    }

    boolean hasComputer() {
        return computerPlaysX || computerPlaysO;
    }

    /** Whether exactly one side is human, so the UI can say "you" and "computer". */
    boolean isSinglePlayer() {
        return computerPlaysX != computerPlaysO;
    }

    @Override
    public String toString() {
        return label;
    }
}
