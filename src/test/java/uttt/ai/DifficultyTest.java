package uttt.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.Random;
import org.junit.jupiter.api.Test;
import uttt.engine.Game;
import uttt.engine.Move;

class DifficultyTest {

    @Test
    void eachLevelHasItsSearchBudget() {
        assertEquals(100, Difficulty.EASY.maxIterations());
        assertEquals(Duration.ofSeconds(1), Difficulty.EASY.timeLimit());
        assertEquals(5_000, Difficulty.MEDIUM.maxIterations());
        assertEquals(Duration.ofSeconds(1), Difficulty.MEDIUM.timeLimit());
        assertEquals(Integer.MAX_VALUE, Difficulty.HARD.maxIterations());
        assertEquals(Duration.ofMillis(1_500), Difficulty.HARD.timeLimit());
    }

    @Test
    void anAgentWithTheSameRandomSourcePlaysTheSameMoves() {
        // java.util.Random, the generator the browser version uses instead of SplittableRandom.
        Move first = Difficulty.MEDIUM.createAgent(new Random(42)).chooseMove(new Game());
        Move second = Difficulty.MEDIUM.createAgent(new Random(42)).chooseMove(new Game());
        assertEquals(first, second);
        assertTrue(new Game().isLegal(first));
    }
}
