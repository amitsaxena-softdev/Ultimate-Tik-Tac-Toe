package uttt.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.SplittableRandom;
import org.junit.jupiter.api.Test;
import uttt.engine.Game;
import uttt.engine.Move;
import uttt.engine.Player;
import uttt.engine.Status;

class MctsAgentTest {

    private static Agent agent(int iterations, long seed) {
        return new MctsAgent(iterations, Duration.ofSeconds(10), new SplittableRandom(seed));
    }

    /** A listener that writes each report down as "1000", or as "2500 done" for the last one. */
    private static SearchListener recordingInto(List<String> reports) {
        return (iterations, done) -> reports.add(iterations + (done ? " done" : ""));
    }

    @Test
    void alwaysChoosesALegalMove() {
        Random random = new Random(1);
        Agent agent = agent(200, 1);
        for (int i = 0; i < 50; i++) {
            Game game = new Game();
            int randomMoves = random.nextInt(40);
            for (int j = 0; j < randomMoves && !game.isOver(); j++) {
                List<Move> moves = game.legalMoves();
                game.play(moves.get(random.nextInt(moves.size())));
            }
            if (!game.isOver()) {
                String before = game.toString();
                Move move = agent.chooseMove(game);
                assertTrue(game.isLegal(move), move + " is not legal in\n" + game);
                assertEquals(before, game.toString(), "the agent must not modify the game");
            }
        }
    }

    @Test
    void takesAWinningMoveWhenOneIsAvailable() {
        // X owns boards 0 and 1 and may play anywhere: only cell 0 of board 2 wins at once.
        Game game = Game.fromGrid("""
                X X X | X X X | . X X
                . . . | . . . | . . .
                . . . | . . . | . . .
                ------+-------+------
                . . . | . . . | . . .
                . . . | . . . | . . .
                . . . | . . . | . . .
                ------+-------+------
                . . . | . . . | . . .
                . . . | . . . | . . .
                . . . | . . . | . . .
                """, Player.X);

        assertEquals(Move.of(2, 0), agent(2_000, 2).chooseMove(game));
    }

    @Test
    void doesNotSendTheOpponentWhereTheyWin() {
        // O threatens to win on board 2. X must play in board 4; cell 2 would send O to board 2,
        // and cells 0 and 1 would send O to a decided board, giving a free choice — all three lose.
        Game game = Game.fromGrid("""
                O O O | O O O | . O O
                . . . | . . . | . . .
                . . . | . . . | . . .
                ------+-------+------
                . . . | . . . | . . .
                . . . | . . . | . . .
                . . . | . . . | . . .
                ------+-------+------
                . . . | . . . | . . .
                . . . | . . . | . . .
                . . . | . . . | . . .
                """, Player.X, 4);

        Move move = agent(2_000, 3).chooseMove(game);

        assertEquals(4, move.board());
        assertTrue(move.cell() >= 3, "X chose the losing move " + move);
    }

    @Test
    void beatsARandomPlayer() {
        int wins = 0;
        int games = 10;
        for (int i = 0; i < games; i++) {
            Player mctsSide = i % 2 == 0 ? Player.X : Player.O;
            Agent mcts = agent(300, i);
            Agent random = new RandomAgent(new SplittableRandom(100 + i));
            Game game = new Game();
            while (!game.isOver()) {
                Agent toMove = game.currentPlayer() == mctsSide ? mcts : random;
                game.play(toMove.chooseMove(game));
            }
            if (game.status() == Status.wonBy(mctsSide)) {
                wins++;
            }
        }
        assertTrue(wins >= 9, "MCTS won only " + wins + " of " + games + " games against random play");
    }

    @Test
    void respectsTheTimeLimit() {
        Agent agent = new MctsAgent(Integer.MAX_VALUE, Duration.ofMillis(100), new SplittableRandom(4));
        Move move = assertTimeoutPreemptively(Duration.ofSeconds(2), () -> agent.chooseMove(new Game()));
        assertTrue(new Game().isLegal(move));
    }

    @Test
    void stopsEarlyWhenInterrupted() {
        Agent agent = new MctsAgent(Integer.MAX_VALUE, Duration.ofMinutes(1), new SplittableRandom(5));
        Move move = assertTimeoutPreemptively(Duration.ofSeconds(2), () -> {
            Thread.currentThread().interrupt(); // as a UI does when the user starts a new game
            try {
                return agent.chooseMove(new Game());
            } finally {
                Thread.interrupted(); // clear the flag
            }
        });
        assertTrue(new Game().isLegal(move));
    }

    @Test
    void rejectsAFinishedGame() {
        Game finished = Game.fromGrid("""
                X X X | X X X | X X X
                . . . | . . . | . . .
                . . . | . . . | . . .
                . . . | . . . | . . .
                . . . | . . . | . . .
                . . . | . . . | . . .
                . . . | . . . | . . .
                . . . | . . . | . . .
                . . . | . . . | . . .
                """, Player.O);

        assertThrows(IllegalArgumentException.class, () -> agent(10, 6).chooseMove(finished));
        assertThrows(IllegalArgumentException.class,
                () -> new RandomAgent(new SplittableRandom(7)).chooseMove(finished));
    }

    @Test
    void rejectsInvalidSettings() {
        SplittableRandom random = new SplittableRandom();
        assertThrows(IllegalArgumentException.class, () -> new MctsAgent(0, Duration.ofSeconds(1), random));
        assertThrows(IllegalArgumentException.class, () -> new MctsAgent(10, Duration.ZERO, random));
    }

    @Test
    void everyDifficultyProducesAWorkingAgent() {
        for (Difficulty difficulty : Difficulty.values()) {
            Move move = difficulty.createAgent().chooseMove(new Game());
            assertTrue(new Game().isLegal(move), difficulty + " chose an illegal move");
        }
    }

    @Test
    void reportsProgressEveryThousandIterationsAndOnceAtTheEnd() {
        List<String> reports = new ArrayList<>();
        MctsAgent agent = new MctsAgent(2_500, Duration.ofSeconds(10), new SplittableRandom(8));

        agent.chooseMove(new Game(), recordingInto(reports));

        assertEquals(List.of("1000", "2000", "2500 done"), reports);
    }

    @Test
    void reportsAFinishedSearchAtOnceWhenOnlyOneMoveIsLegal() {
        // X must play in board 4, where only cell 8 is free.
        Game game = Game.fromGrid("""
                . . . | . . . | . . .
                . . . | . . . | . . .
                . . . | . . . | . . .
                ------+-------+------
                . . . | X O X | . . .
                . . . | O X O | . . .
                . . . | O X . | . . .
                ------+-------+------
                . . . | . . . | . . .
                . . . | . . . | . . .
                . . . | . . . | . . .
                """, Player.X, 4);
        List<String> reports = new ArrayList<>();
        MctsAgent agent = new MctsAgent(2_500, Duration.ofSeconds(10), new SplittableRandom(9));

        Move move = agent.chooseMove(game, recordingInto(reports));

        assertEquals(Move.of(4, 8), move);
        assertEquals(List.of("0 done"), reports);
    }

    @Test
    void chooseMoveWithoutAListenerPlaysLikeChooseMoveWithOne() {
        Move silent = new MctsAgent(500, Duration.ofSeconds(10), new SplittableRandom(10))
                .chooseMove(new Game());
        Move reported = new MctsAgent(500, Duration.ofSeconds(10), new SplittableRandom(10))
                .chooseMove(new Game(), SearchListener.NONE);
        assertEquals(silent, reported);
    }

    @Test
    void rejectsAMissingListener() {
        MctsAgent agent = new MctsAgent(10, Duration.ofSeconds(1), new SplittableRandom(11));
        assertThrows(NullPointerException.class, () -> agent.chooseMove(new Game(), null));
    }
}
