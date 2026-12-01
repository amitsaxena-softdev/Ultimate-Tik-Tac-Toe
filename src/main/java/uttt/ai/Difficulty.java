package uttt.ai;

import java.time.Duration;
import java.util.SplittableRandom;
import java.util.random.RandomGenerator;

/** Strength levels of the computer opponent, set by how much searching it does per move. */
public enum Difficulty {
    EASY("Easy", 100, Duration.ofSeconds(1)),
    MEDIUM("Medium", 5_000, Duration.ofSeconds(1)),
    HARD("Hard", Integer.MAX_VALUE, Duration.ofMillis(1_500));

    private final String label;
    private final int maxIterations;
    private final Duration timeLimit;

    Difficulty(String label, int maxIterations, Duration timeLimit) {
        this.label = label;
        this.maxIterations = maxIterations;
        this.timeLimit = timeLimit;
    }

    /** Creates a fresh computer player of this strength. */
    public MctsAgent createAgent() {
        return createAgent(new SplittableRandom());
    }

    /**
     * Creates a computer player of this strength that draws its random numbers from {@code random}:
     * a seeded generator for reproducible play, or {@link java.util.Random} where
     * {@link SplittableRandom} is not available.
     */
    public MctsAgent createAgent(RandomGenerator random) {
        return new MctsAgent(maxIterations, timeLimit, random);
    }

    /** The most iterations a search may run per move; {@link Integer#MAX_VALUE} means no limit. */
    public int maxIterations() {
        return maxIterations;
    }

    /** The most time a search may take per move. */
    public Duration timeLimit() {
        return timeLimit;
    }

    @Override
    public String toString() {
        return label;
    }
}
