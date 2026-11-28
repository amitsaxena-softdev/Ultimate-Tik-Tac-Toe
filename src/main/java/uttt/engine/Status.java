package uttt.engine;

import java.util.Optional;

/** State of a small board or of the whole game. */
public enum Status {
    IN_PROGRESS,
    X_WON,
    O_WON,
    DRAW;

    /** Returns the status for a win by {@code player}. */
    public static Status wonBy(Player player) {
        return player == Player.X ? X_WON : O_WON;
    }

    /** Whether no further moves can change this status. */
    public boolean isDecided() {
        return this != IN_PROGRESS;
    }

    /** The winning player, or empty for a draw or an undecided status. */
    public Optional<Player> winner() {
        switch (this) {
            case X_WON:
                return Optional.of(Player.X);
            case O_WON:
                return Optional.of(Player.O);
            default:
                return Optional.empty();
        }
    }
}
