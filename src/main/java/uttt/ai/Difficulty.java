package uttt.ai;

import java.time.Duration;
import java.util.SplittableRandom;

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
    public Agent createAgent() {
        return new MctsAgent(maxIterations, timeLimit, new SplittableRandom());
    }

    @Override
    public String toString() {
        return label;
    }
}
