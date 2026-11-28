package uttt.ai;

import uttt.engine.Game;
import uttt.engine.Move;

/** A computer player. */
@FunctionalInterface
public interface Agent {

    /**
     * Chooses a move for the player whose turn it is.
     *
     * <p>Implementations must not modify {@code game}, and long-running ones should return
     * promptly once the calling thread is interrupted.
     *
     * @throws IllegalArgumentException if the game is already over
     */
    Move chooseMove(Game game);
}
