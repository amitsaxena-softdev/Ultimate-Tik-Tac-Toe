package uttt.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.InvocationTargetException;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import javax.swing.SwingUtilities;
import org.junit.jupiter.api.Test;
import uttt.engine.Game;
import uttt.engine.Move;
import uttt.engine.Player;

/** Drives the real panel through the Swing event thread, as clicks would. */
class GamePanelTest {

    @Test
    void theComputerRepliesInTheBoardItWasSentTo() throws Exception {
        GamePanel panel = onEdt(GamePanel::new); // starts as "You (X) vs computer"

        onEdt(() -> panel.playHumanMove(Move.of(0, 4)));
        awaitOnEdt(() -> panel.game().moveCount() == 2, Duration.ofSeconds(10));

        Game game = onEdt(panel::game);
        assertEquals(Player.X, game.currentPlayer());
        assertEquals(4, game.lastMove().orElseThrow().board());
    }

    @Test
    void anIllegalClickIsExplainedAndIgnored() throws Exception {
        GamePanel panel = onEdt(GamePanel::new);
        onEdt(() -> panel.setMode(Mode.HUMAN_VS_HUMAN));

        onEdt(() -> panel.playHumanMove(Move.of(0, 4)));
        onEdt(() -> panel.playHumanMove(Move.of(0, 0))); // O must play in board 4

        assertEquals(1, (int) onEdt(() -> panel.game().moveCount()));
        assertTrue(onEdt(panel::statusText).contains("You must play in the highlighted board"));
    }

    @Test
    void clicksAreIgnoredWhileTheComputerIsThinking() throws Exception {
        GamePanel panel = onEdt(GamePanel::new);
        onEdt(() -> panel.setMode(Mode.COMPUTER_VS_HUMAN)); // the computer (X) starts thinking

        onEdt(() -> panel.playHumanMove(Move.of(4, 4)));

        assertEquals(0, (int) onEdt(() -> panel.game().moveCount()));
        awaitOnEdt(() -> panel.game().moveCount() == 1, Duration.ofSeconds(10));
    }

    @Test
    void aNewGameDiscardsTheComputersPendingMove() throws Exception {
        GamePanel panel = onEdt(GamePanel::new);
        onEdt(() -> panel.setMode(Mode.COMPUTER_VS_HUMAN)); // the computer (X) starts thinking
        onEdt(() -> panel.setMode(Mode.HUMAN_VS_HUMAN)); // ...and is interrupted by a new game

        Thread.sleep(1_000); // longer than the computer's minimum thinking time

        assertEquals(0, (int) onEdt(() -> panel.game().moveCount()));
    }

    private static <T> T onEdt(Supplier<T> action) throws InterruptedException, InvocationTargetException {
        AtomicReference<T> result = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> result.set(action.get()));
        return result.get();
    }

    private static void onEdt(Runnable action) throws InterruptedException, InvocationTargetException {
        SwingUtilities.invokeAndWait(action);
    }

    private static void awaitOnEdt(BooleanSupplier condition, Duration timeout) throws Exception {
        long deadline = System.nanoTime() + timeout.toNanos();
        while (!onEdt(condition::getAsBoolean)) {
            if (System.nanoTime() > deadline) {
                throw new AssertionError("Condition not met within " + timeout);
            }
            Thread.sleep(20);
        }
    }
}
