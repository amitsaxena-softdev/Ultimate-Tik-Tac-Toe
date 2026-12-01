package uttt.ai;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.random.RandomGenerator;
import uttt.engine.Game;
import uttt.engine.Move;
import uttt.engine.Player;
import uttt.engine.Status;

/**
 * A computer player based on Monte Carlo Tree Search (MCTS) with the UCT selection rule.
 *
 * <p>Instead of hand-written evaluation rules, the agent estimates how good a move is by playing
 * many random games from it. Each iteration has four steps:
 *
 * <ol>
 *   <li><b>Selection</b> – walk down the search tree, choosing children by the UCT formula, which
 *       balances moves that have scored well (exploitation) with moves tried rarely (exploration).
 *   <li><b>Expansion</b> – add one untried move as a new node.
 *   <li><b>Simulation</b> – finish the game from there with random moves.
 *   <li><b>Backpropagation</b> – credit the result to every node on the path.
 * </ol>
 *
 * After the budget runs out, the most visited move is played. More iterations make a stronger
 * player, which is how {@link Difficulty} levels are implemented.
 */
public final class MctsAgent implements Agent {

    /** Exploration weight in the UCT formula; √2 is the textbook value. */
    private static final double EXPLORATION = Math.sqrt(2);

    /** How often, in iterations, a {@link SearchListener} hears about progress. */
    static final int PROGRESS_INTERVAL = 1_000;

    private final int maxIterations;
    private final Duration timeLimit;
    private final RandomGenerator random;

    /**
     * @param maxIterations the maximum number of iterations per move (at least 1)
     * @param timeLimit the maximum thinking time per move
     * @param random the source of randomness; pass a seeded generator for reproducible play
     */
    public MctsAgent(int maxIterations, Duration timeLimit, RandomGenerator random) {
        if (maxIterations < 1) {
            throw new IllegalArgumentException("maxIterations must be positive, got " + maxIterations);
        }
        if (timeLimit.isNegative() || timeLimit.isZero()) {
            throw new IllegalArgumentException("timeLimit must be positive, got " + timeLimit);
        }
        this.maxIterations = maxIterations;
        this.timeLimit = timeLimit;
        this.random = Objects.requireNonNull(random, "random");
    }

    @Override
    public Move chooseMove(Game game) {
        return chooseMove(game, SearchListener.NONE);
    }

    /**
     * Like {@link #chooseMove(Game)}, and reports the number of completed iterations to
     * {@code listener} while the search runs: every {@value #PROGRESS_INTERVAL} iterations and once
     * more at the end.
     */
    public Move chooseMove(Game game, SearchListener listener) {
        Objects.requireNonNull(listener, "listener");
        List<Move> moves = game.legalMoves();
        if (moves.isEmpty()) {
            throw new IllegalArgumentException("The game is already over");
        }
        if (moves.size() == 1) {
            listener.onProgress(0, true);
            return moves.get(0);
        }

        Node root = new Node(null, null, game.currentPlayer().opponent(), moves);
        long deadline = System.nanoTime() + timeLimit.toNanos();
        int iterations = 0;
        while (iterations < maxIterations && System.nanoTime() < deadline) {
            if (Thread.currentThread().isInterrupted()) {
                break;
            }
            Game state = game.copy();
            Node node = select(root, state);
            node = expand(node, state);
            Status result = simulate(state);
            backpropagate(node, result);
            iterations++;
            if (iterations % PROGRESS_INTERVAL == 0) {
                listener.onProgress(iterations, false);
            }
        }
        listener.onProgress(iterations, true);
        return root.children.isEmpty() ? moves.get(0) : root.mostVisitedChild().move;
    }

    /** Descends through fully expanded nodes, applying each chosen move to {@code state}. */
    private static Node select(Node node, Game state) {
        while (node.untriedMoves.isEmpty() && !node.children.isEmpty()) {
            node = node.bestUctChild();
            state.play(node.move);
        }
        return node;
    }

    /** Adds a child for one random untried move, unless {@code node} is terminal. */
    private Node expand(Node node, Game state) {
        if (node.untriedMoves.isEmpty()) {
            return node; // terminal position
        }
        Move move = removeRandom(node.untriedMoves);
        Player mover = state.currentPlayer();
        state.play(move);
        Node child = new Node(node, move, mover, state.legalMoves());
        node.children.add(child);
        return child;
    }

    /** Plays random moves until the game ends and returns the result. */
    private Status simulate(Game state) {
        while (!state.isOver()) {
            List<Move> moves = state.legalMoves();
            state.play(moves.get(random.nextInt(moves.size())));
        }
        return state.status();
    }

    private static void backpropagate(Node node, Status result) {
        for (; node != null; node = node.parent) {
            node.visits++;
            node.score += reward(result, node.playerJustMoved);
        }
    }

    /** 1 for a win, ½ for a draw and 0 for a loss, from {@code player}'s point of view. */
    private static double reward(Status result, Player player) {
        if (result == Status.DRAW) {
            return 0.5;
        }
        return result == Status.wonBy(player) ? 1.0 : 0.0;
    }

    private Move removeRandom(List<Move> moves) {
        int index = random.nextInt(moves.size());
        int last = moves.size() - 1;
        Move chosen = moves.get(index);
        moves.set(index, moves.get(last));
        moves.remove(last);
        return chosen;
    }

    /** A position in the search tree, reached by playing {@link #move}. */
    private static final class Node {

        final Node parent;
        final Move move;
        /** The player who made {@link #move}; {@link #score} is from their point of view. */
        final Player playerJustMoved;
        final List<Move> untriedMoves;
        final List<Node> children = new ArrayList<>();
        int visits;
        double score;

        Node(Node parent, Move move, Player playerJustMoved, List<Move> untriedMoves) {
            this.parent = parent;
            this.move = move;
            this.playerJustMoved = playerJustMoved;
            this.untriedMoves = untriedMoves;
        }

        /** The child maximising {@code score/visits + C·sqrt(ln(N)/visits)}. */
        Node bestUctChild() {
            double logVisits = Math.log(visits);
            Node best = null;
            double bestValue = Double.NEGATIVE_INFINITY;
            for (Node child : children) {
                double value = child.score / child.visits
                        + EXPLORATION * Math.sqrt(logVisits / child.visits);
                if (value > bestValue) {
                    bestValue = value;
                    best = child;
                }
            }
            return best;
        }

        Node mostVisitedChild() {
            Node best = children.get(0);
            for (Node child : children) {
                if (child.visits > best.visits) {
                    best = child;
                }
            }
            return best;
        }
    }
}
