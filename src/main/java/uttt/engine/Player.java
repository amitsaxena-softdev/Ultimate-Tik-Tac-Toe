package uttt.engine;

/** The two sides of a game. {@link #X} always moves first. */
public enum Player {
    X,
    O;

    /** Returns the other player. */
    public Player opponent() {
        return this == X ? O : X;
    }
}
