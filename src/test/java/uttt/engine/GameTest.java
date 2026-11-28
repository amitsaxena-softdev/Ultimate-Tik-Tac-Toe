package uttt.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.Random;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class GameTest {

    @Nested
    @DisplayName("A new game")
    class NewGame {

        private final Game game = new Game();

        @Test
        void startsEmptyWithXToMove() {
            assertEquals(Player.X, game.currentPlayer());
            assertEquals(Status.IN_PROGRESS, game.status());
            assertEquals(0, game.moveCount());
            assertEquals(Optional.empty(), game.lastMove());
            for (int board = 0; board < 9; board++) {
                assertEquals(Status.IN_PROGRESS, game.boardStatus(board));
                for (int cell = 0; cell < 9; cell++) {
                    assertEquals(Optional.empty(), game.owner(board, cell));
                }
            }
        }

        @Test
        void allowsTheFirstMoveAnywhere() {
            assertEquals(OptionalInt.empty(), game.forcedBoard());
            assertEquals(81, game.legalMoves().size());
        }
    }

    @Nested
    @DisplayName("Playing a move")
    class PlayingMoves {

        private final Game game = new Game();

        @Test
        void placesTheMarkAndPassesTheTurn() {
            game.play(Move.of(0, 4));

            assertEquals(Optional.of(Player.X), game.owner(0, 4));
            assertEquals(Player.O, game.currentPlayer());
            assertEquals(Optional.of(Move.of(0, 4)), game.lastMove());
            assertEquals(1, game.moveCount());
        }

        @Test
        void sendsTheOpponentToTheBoardMatchingTheCell() {
            game.play(Move.of(0, 4));

            assertEquals(OptionalInt.of(4), game.forcedBoard());
            assertTrue(game.isPlayable(4));
            assertFalse(game.isPlayable(0));
            assertTrue(game.legalMoves().stream().allMatch(move -> move.board() == 4));
        }

        @Test
        void rejectsAMoveOutsideTheForcedBoard() {
            game.play(Move.of(0, 4));

            assertFalse(game.isLegal(Move.of(2, 2)));
            IllegalArgumentException error =
                    assertThrows(IllegalArgumentException.class, () -> game.play(Move.of(2, 2)));
            assertEquals("Must play in board 4, not board 2", error.getMessage());
        }

        @Test
        void rejectsAnOccupiedCell() {
            game.play(Move.of(4, 4));

            assertFalse(game.isLegal(Move.of(4, 4)));
            assertThrows(IllegalArgumentException.class, () -> game.play(Move.of(4, 4)));
            assertEquals(Player.O, game.currentPlayer(), "a rejected move must not change the turn");
        }

        @Test
        void rejectsNull() {
            assertThrows(NullPointerException.class, () -> game.play(null));
        }
    }

    @Nested
    @DisplayName("Small boards")
    class SmallBoards {

        @ParameterizedTest(name = "line {0}")
        @MethodSource("uttt.engine.GameTest#lines")
        void areWonByThreeInARow(int line) {
            List<Integer> cells = squaresOf(line);
            String[] boards = emptyBoards();
            boards[0] = boardWith('X', cells.get(0), cells.get(1));
            Game game = Game.fromGrid(grid(boards), Player.X, 0);

            game.play(Move.of(0, cells.get(2)));

            assertEquals(Status.X_WON, game.boardStatus(0));
            assertFalse(game.isOver(), "one small board does not decide the game");
        }

        @Test
        void areDrawnWhenFullWithoutALine() {
            String[] boards = emptyBoards();
            boards[0] = "XOXXOOOX."; // the last cell completes a draw
            Game game = Game.fromGrid(grid(boards), Player.O, 0);

            game.play(Move.of(0, 8));

            assertEquals(Status.DRAW, game.boardStatus(0));
        }

        @Test
        void cannotBePlayedOnceDecided() {
            String[] boards = emptyBoards();
            boards[2] = "XXX......";
            Game game = Game.fromGrid(grid(boards), Player.O);

            assertFalse(game.isPlayable(2));
            assertFalse(game.isLegal(Move.of(2, 5)));
            IllegalArgumentException error =
                    assertThrows(IllegalArgumentException.class, () -> game.play(Move.of(2, 5)));
            assertEquals("Board 2 is already decided", error.getMessage());
        }

        @Test
        void sendingTheOpponentToADecidedBoardGivesAFreeChoice() {
            String[] boards = emptyBoards();
            boards[2] = "XXX......";
            Game game = Game.fromGrid(grid(boards), Player.O, 0);

            game.play(Move.of(0, 2)); // would send X to board 2, which is already won

            assertEquals(OptionalInt.empty(), game.forcedBoard());
            List<Move> moves = game.legalMoves();
            assertEquals(8 * 9 - 1, moves.size());
            assertTrue(moves.stream().noneMatch(move -> move.board() == 2));
        }

        @Test
        void aMoveThatDecidesItsOwnBoardFreesTheNextMove() {
            String[] boards = emptyBoards();
            boards[4] = "...X.X...";
            Game game = Game.fromGrid(grid(boards), Player.X, 4);

            game.play(Move.of(4, 4)); // wins board 4 and would send O straight back there

            assertEquals(Status.X_WON, game.boardStatus(4));
            assertEquals(OptionalInt.empty(), game.forcedBoard());
        }
    }

    @Nested
    @DisplayName("The whole game")
    class WholeGame {

        @ParameterizedTest(name = "line {0}")
        @MethodSource("uttt.engine.GameTest#lines")
        void isWonByThreeBoardsInARow(int line) {
            List<Integer> winning = squaresOf(line);
            String[] boards = emptyBoards();
            boards[winning.get(0)] = "XXX......";
            boards[winning.get(1)] = "XXX......";
            boards[winning.get(2)] = ".XX......";
            Game game = Game.fromGrid(grid(boards), Player.X, winning.get(2));

            game.play(Move.of(winning.get(2), 0));

            assertEquals(Status.X_WON, game.status());
            assertEquals(winning, game.winningLine());
            assertTrue(game.legalMoves().isEmpty());
        }

        @Test
        @DisplayName("credits an anti-diagonal win to the player who made it (regression)")
        void antiDiagonalWinIsCreditedToTheWinner() {
            Game game = Game.fromGrid("""
                    O O O | . . . | X X X
                    . . . | . . . | . . .
                    . . . | . . . | . . .
                    ------+-------+------
                    . . . | X X X | . . .
                    . . . | . . . | . . .
                    . . . | . . . | . . .
                    ------+-------+------
                    X X X | . . . | . . .
                    . . . | . . . | . . .
                    . . . | . . . | . . .
                    """, Player.O);

            assertEquals(Status.X_WON, game.status());
            assertEquals(List.of(2, 4, 6), game.winningLine());
        }

        @Test
        @DisplayName("is drawn once every board is decided without a line, even with free cells (regression)")
        void isDrawnWhenNoBoardIsLeftToPlay() {
            Game game = Game.fromGrid("""
                    X X X | O O O | X X X
                    . . . | . . . | . . .
                    . . . | . . . | . . .
                    ------+-------+------
                    X X X | O O O | O O O
                    . . . | . . . | . . .
                    . . . | . . . | . . .
                    ------+-------+------
                    O O O | X X X | X X X
                    . . . | . . . | . . .
                    . . . | . . . | . . .
                    """, Player.X);

            assertEquals(Status.DRAW, game.status());
            assertTrue(game.legalMoves().isEmpty());
            assertEquals(List.of(), game.winningLine());
        }

        @Test
        void rejectsMovesOnceOver() {
            String[] boards = emptyBoards();
            boards[0] = boards[1] = boards[2] = "XXX......";
            Game game = Game.fromGrid(grid(boards), Player.O);

            assertTrue(game.isOver());
            assertFalse(game.isLegal(Move.of(5, 5)));
            assertThrows(IllegalStateException.class, () -> game.play(Move.of(5, 5)));
        }

        @Test
        void randomGamesAlwaysEndInAConsistentState() {
            Random random = new Random(42);
            for (int i = 0; i < 1_000; i++) {
                Game game = new Game();
                while (!game.isOver()) {
                    List<Move> moves = game.legalMoves();
                    assertFalse(moves.isEmpty(), "an unfinished game must offer a move");
                    Move move = moves.get(random.nextInt(moves.size()));
                    Player mover = game.currentPlayer();
                    game.play(move);
                    assertEquals(Optional.of(mover), game.owner(move.board(), move.cell()));
                }
                assertTrue(game.moveCount() <= 81);
                assertEquals(game.status() == Status.DRAW, game.winningLine().isEmpty());
                game.status().winner().ifPresent(winner ->
                        game.winningLine().forEach(board ->
                                assertEquals(Status.wonBy(winner), game.boardStatus(board))));
            }
        }
    }

    @Nested
    @DisplayName("Copies and text grids")
    class CopiesAndGrids {

        @Test
        void copiesAreIndependent() {
            Game original = new Game();
            original.play(Move.of(0, 4));

            Game copy = original.copy();
            copy.play(Move.of(4, 0));

            assertEquals(1, original.moveCount());
            assertEquals(Optional.empty(), original.owner(4, 0));
            assertEquals(Player.O, original.currentPlayer());
            assertNotEquals(original.toString(), copy.toString());
        }

        @Test
        void toStringAndFromGridRoundTrip() {
            Game game = new Game();
            Random random = new Random(7);
            for (int i = 0; i < 30 && !game.isOver(); i++) {
                List<Move> moves = game.legalMoves();
                game.play(moves.get(random.nextInt(moves.size())));
            }

            Game parsed = Game.fromGrid(game.toString(), game.currentPlayer());

            assertEquals(game.toString(), parsed.toString());
            assertEquals(game.status(), parsed.status());
            for (int board = 0; board < 9; board++) {
                assertEquals(game.boardStatus(board), parsed.boardStatus(board));
            }
        }

        @Test
        void rejectsMalformedGrids() {
            String[] boards = emptyBoards();
            String valid = grid(boards);
            assertThrows(IllegalArgumentException.class, () -> Game.fromGrid("X X X", Player.X));
            assertThrows(IllegalArgumentException.class, () -> Game.fromGrid(valid + "X........", Player.X));
            assertThrows(IllegalArgumentException.class,
                    () -> Game.fromGrid(valid.replaceFirst("\\.", ".."), Player.X));
        }

        @Test
        void rejectsAForcedBoardThatIsDecided() {
            String[] boards = emptyBoards();
            boards[3] = "OOO......";
            assertThrows(IllegalArgumentException.class, () -> Game.fromGrid(grid(boards), Player.X, 3));
            assertThrows(IllegalArgumentException.class, () -> Game.fromGrid(grid(boards), Player.X, 9));
        }
    }

    // --- helpers -------------------------------------------------------------------------------

    static IntStream lines() {
        return IntStream.of(Lines.ALL);
    }

    /** The squares (0–8) contained in a line mask, in ascending order. */
    private static List<Integer> squaresOf(int line) {
        List<Integer> squares = new ArrayList<>();
        for (int i = 0; i < 9; i++) {
            if ((line & (1 << i)) != 0) {
                squares.add(i);
            }
        }
        return squares;
    }

    private static String[] emptyBoards() {
        return Stream.generate(() -> ".........").limit(9).toArray(String[]::new);
    }

    /** A small board (in cell order) with {@code symbol} on the given cells. */
    private static String boardWith(char symbol, int... cells) {
        char[] board = ".........".toCharArray();
        for (int cell : cells) {
            board[cell] = symbol;
        }
        return new String(board);
    }

    /** Converts nine small boards, each listed in cell order, into a 9×9 grid. */
    private static String grid(String... boards) {
        StringBuilder text = new StringBuilder();
        for (int row = 0; row < 9; row++) {
            for (int column = 0; column < 9; column++) {
                Move move = Move.at(row, column);
                text.append(boards[move.board()].charAt(move.cell()));
            }
            text.append('\n');
        }
        return text.toString();
    }
}
