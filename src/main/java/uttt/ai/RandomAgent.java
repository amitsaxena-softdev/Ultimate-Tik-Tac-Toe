package uttt.ai;

import java.util.List;
import java.util.Objects;
import java.util.random.RandomGenerator;
import uttt.engine.Game;
import uttt.engine.Move;

/** Plays a uniformly random legal move. Useful as a baseline opponent in tests. */
public final class RandomAgent implements Agent {

    private final RandomGenerator random;

    public RandomAgent(RandomGenerator random) {
        this.random = Objects.requireNonNull(random, "random");
    }

    @Override
    public Move chooseMove(Game game) {
        List<Move> moves = game.legalMoves();
        if (moves.isEmpty()) {
            throw new IllegalArgumentException("The game is already over");
        }
        return moves.get(random.nextInt(moves.size()));
    }
}
