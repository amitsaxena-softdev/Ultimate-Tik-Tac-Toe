package uttt.engine;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.OptionalInt;

/**
 * The state and rules of a game of Ultimate Tic-Tac-Toe.
 *
 * <h2>Rules</h2>
 *
 * <ul>
 *   <li>The big board is a 3×3 grid of small tic-tac-toe boards. X moves first.
 *   <li>The cell you play in decides the board your opponent must play in next: playing the
 *       top-right cell of any board sends them to the top-right board.
 *   <li>If that board is already decided (won or full), they may play in any undecided board.
 *   <li>Three in a row on a small board wins it. Three won boards in a row wins the game.
 *   <li>When every board is decided and nobody has three boards in a row, the game is a draw.
 * </ul>
 *
 * <h2>Representation</h2>
 *
 * Each small board is stored as two 9-bit masks, one per player, and the big board as masks of the
 * boards each player has won. Detecting a win is then a single table lookup (see {@link Lines}),
 * and {@link #copy() copying} a game – which the AI does thousands of times per move – costs a few
 * small array copies.
 *
 * <p>Instances are mutable and not thread-safe. Hand other threads a {@link #copy()}.
 */
public final class Game {

    private static final int ANY_BOARD = -1;

    /** {@code xCells[b]} has bit {@code c} set when X occupies cell {@code c} of board {@code b}. */
    private final int[] xCells;
    private final int[] oCells;
    private final Status[] boardStatus;

    /** Big-board masks: boards won by X, won by O, and decided (won or drawn). */
    private int xBoards;
    private int oBoards;
    private int decidedBoards;

    private Player currentPlayer;
    private int forcedBoard;
    private Status status;
    private Move lastMove;
    private int moveCount;

    /** Creates a game in its starting position: all boards empty, X to move anywhere. */
    public Game() {
        xCells = new int[9];
        oCells = new int[9];
        boardStatus = new Status[9];
        Arrays.fill(boardStatus, Status.IN_PROGRESS);
        currentPlayer = Player.X;
        forcedBoard = ANY_BOARD;
        status = Status.IN_PROGRESS;
    }

    private Game(Game other) {
        xCells = other.xCells.clone();
        oCells = other.oCells.clone();
        boardStatus = other.boardStatus.clone();
        xBoards = other.xBoards;
        oBoards = other.oBoards;
        decidedBoards = other.decidedBoards;
        currentPlayer = other.currentPlayer;
        forcedBoard = other.forcedBoard;
        status = other.status;
        lastMove = other.lastMove;
        moveCount = other.moveCount;
    }

    /** Returns an independent copy of this game. */
    public Game copy() {
        return new Game(this);
    }

    /**
     * Builds a position from a 9×9 text grid in the format produced by {@link #toString()}, with
     * the given player to move and a free choice of board.
     *
     * @see #fromGrid(String, Player, int)
     */
    public static Game fromGrid(String grid, Player toMove) {
        return parse(grid, toMove, ANY_BOARD);
    }

    /**
     * Builds a position from a 9×9 text grid, for tests, debugging and puzzles.
     *
     * <p>Each of the nine non-blank rows lists nine cells as {@code X}, {@code O} or {@code .};
     * any other characters (spaces, {@code |}, {@code -}, {@code +}) are ignored. The position
     * does not have to be reachable in a real game.
     *
     * @param grid the 9×9 grid
     * @param toMove the player to move
     * @param forcedBoard the board {@code toMove} must play in; it must be undecided
     * @throws IllegalArgumentException if the grid is malformed or the forced board is invalid
     */
    public static Game fromGrid(String grid, Player toMove, int forcedBoard) {
        Move.requireIndex(forcedBoard, "forcedBoard");
        return parse(grid, toMove, forcedBoard);
    }

    private static Game parse(String grid, Player toMove, int forcedBoard) {
        Objects.requireNonNull(grid, "grid");
        Objects.requireNonNull(toMove, "toMove");
        Game game = new Game();
        int row = 0;
        for (String line : grid.split("\\R")) {
            String cells = line.replaceAll("[^XO.]", "");
            if (cells.isEmpty()) {
                continue;
            }
            if (row == 9) {
                throw new IllegalArgumentException("Grid has more than 9 rows");
            }
            if (cells.length() != 9) {
                throw new IllegalArgumentException(
                        "Row " + (row + 1) + " must have 9 cells but has " + cells.length() + ": " + line);
            }
            for (int column = 0; column < 9; column++) {
                char symbol = cells.charAt(column);
                if (symbol != '.') {
                    Move move = Move.at(row, column);
                    int[] owner = symbol == 'X' ? game.xCells : game.oCells;
                    owner[move.board()] |= 1 << move.cell();
                    game.moveCount++;
                }
            }
            row++;
        }
        if (row != 9) {
            throw new IllegalArgumentException("Grid must have 9 rows but has " + row);
        }
        for (int board = 0; board < 9; board++) {
            game.updateBoard(board);
        }
        game.status = game.computeStatus();
        game.currentPlayer = toMove;
        if (forcedBoard != ANY_BOARD && game.boardStatus[forcedBoard].isDecided()) {
            throw new IllegalArgumentException("Forced board " + forcedBoard + " is already decided");
        }
        game.forcedBoard = forcedBoard;
        return game;
    }

    /** The player whose turn it is. */
    public Player currentPlayer() {
        return currentPlayer;
    }

    /** The status of the whole game. */
    public Status status() {
        return status;
    }

    /** Whether the game has been won or drawn. */
    public boolean isOver() {
        return status.isDecided();
    }

    /** The status of one small board. */
    public Status boardStatus(int board) {
        Move.requireIndex(board, "board");
        return boardStatus[board];
    }

    /** The player occupying a cell, or empty if the cell is free. */
    public Optional<Player> owner(int board, int cell) {
        Move.requireIndex(board, "board");
        Move.requireIndex(cell, "cell");
        int bit = 1 << cell;
        if ((xCells[board] & bit) != 0) {
            return Optional.of(Player.X);
        }
        if ((oCells[board] & bit) != 0) {
            return Optional.of(Player.O);
        }
        return Optional.empty();
    }

    /** The board the current player is sent to, or empty if they may choose any undecided board. */
    public OptionalInt forcedBoard() {
        return forcedBoard == ANY_BOARD ? OptionalInt.empty() : OptionalInt.of(forcedBoard);
    }

    /** Whether the current player may place a mark somewhere on {@code board}. */
    public boolean isPlayable(int board) {
        Move.requireIndex(board, "board");
        return !isOver()
                && !boardStatus[board].isDecided()
                && (forcedBoard == ANY_BOARD || forcedBoard == board);
    }

    /** Whether the current player may make {@code move}. */
    public boolean isLegal(Move move) {
        Objects.requireNonNull(move, "move");
        return isPlayable(move.board()) && (occupied(move.board()) & (1 << move.cell())) == 0;
    }

    /** All moves available to the current player; empty once the game is over. */
    public List<Move> legalMoves() {
        List<Move> moves = new ArrayList<>();
        if (isOver()) {
            return moves;
        }
        if (forcedBoard != ANY_BOARD) {
            addFreeCells(forcedBoard, moves);
        } else {
            for (int board = 0; board < 9; board++) {
                if (!boardStatus[board].isDecided()) {
                    addFreeCells(board, moves);
                }
            }
        }
        return moves;
    }

    /** The most recent move, or empty before the first move. */
    public Optional<Move> lastMove() {
        return Optional.ofNullable(lastMove);
    }

    /** The number of marks on the board. */
    public int moveCount() {
        return moveCount;
    }

    /**
     * The three boards forming the winning line on the big board, in ascending order, or an empty
     * list unless the game has been won.
     */
    public List<Integer> winningLine() {
        int line = Lines.lineIn(status == Status.X_WON ? xBoards : status == Status.O_WON ? oBoards : 0);
        List<Integer> boards = new ArrayList<>(3);
        for (int board = 0; board < 9; board++) {
            if ((line & (1 << board)) != 0) {
                boards.add(board);
            }
        }
        return List.copyOf(boards);
    }

    /**
     * Places the current player's mark and passes the turn to the opponent.
     *
     * @throws IllegalStateException if the game is already over
     * @throws IllegalArgumentException if the move breaks the rules
     */
    public void play(Move move) {
        Objects.requireNonNull(move, "move");
        if (isOver()) {
            throw new IllegalStateException("The game is already over: " + status);
        }
        if (!isLegal(move)) {
            throw new IllegalArgumentException(whyIllegal(move));
        }
        int board = move.board();
        if (currentPlayer == Player.X) {
            xCells[board] |= 1 << move.cell();
        } else {
            oCells[board] |= 1 << move.cell();
        }
        updateBoard(board);
        status = computeStatus();
        // Updated after the board above, since a move may send the opponent to the board it just decided.
        forcedBoard = boardStatus[move.cell()].isDecided() ? ANY_BOARD : move.cell();
        currentPlayer = currentPlayer.opponent();
        lastMove = move;
        moveCount++;
    }

    private String whyIllegal(Move move) {
        if (boardStatus[move.board()].isDecided()) {
            return "Board " + move.board() + " is already decided";
        }
        if (forcedBoard != ANY_BOARD && forcedBoard != move.board()) {
            return "Must play in board " + forcedBoard + ", not board " + move.board();
        }
        return "Cell " + move.cell() + " of board " + move.board() + " is already taken";
    }

    private int occupied(int board) {
        return xCells[board] | oCells[board];
    }

    private void addFreeCells(int board, List<Move> moves) {
        int taken = occupied(board);
        for (int cell = 0; cell < 9; cell++) {
            if ((taken & (1 << cell)) == 0) {
                moves.add(Move.of(board, cell));
            }
        }
    }

    private void updateBoard(int board) {
        Status result;
        if (Lines.hasLine(xCells[board])) {
            result = Status.X_WON;
        } else if (Lines.hasLine(oCells[board])) {
            result = Status.O_WON;
        } else if (occupied(board) == Lines.FULL) {
            result = Status.DRAW;
        } else {
            result = Status.IN_PROGRESS;
        }
        boardStatus[board] = result;
        int bit = 1 << board;
        if (result == Status.X_WON) {
            xBoards |= bit;
        } else if (result == Status.O_WON) {
            oBoards |= bit;
        }
        if (result.isDecided()) {
            decidedBoards |= bit;
        }
    }

    private Status computeStatus() {
        if (Lines.hasLine(xBoards)) {
            return Status.X_WON;
        }
        if (Lines.hasLine(oBoards)) {
            return Status.O_WON;
        }
        return decidedBoards == Lines.FULL ? Status.DRAW : Status.IN_PROGRESS;
    }

    /** Renders the position as a 9×9 grid that {@link #fromGrid(String, Player)} can read back. */
    @Override
    public String toString() {
        StringBuilder text = new StringBuilder();
        for (int row = 0; row < 9; row++) {
            if (row == 3 || row == 6) {
                text.append("------+-------+------\n");
            }
            for (int column = 0; column < 9; column++) {
                if (column == 3 || column == 6) {
                    text.append("| ");
                }
                Move move = Move.at(row, column);
                text.append(owner(move.board(), move.cell()).map(Player::name).orElse("."));
                text.append(column == 8 ? "\n" : " ");
            }
        }
        return text.toString();
    }
}
