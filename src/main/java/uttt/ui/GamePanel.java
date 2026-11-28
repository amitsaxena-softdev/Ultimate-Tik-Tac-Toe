package uttt.ui;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.concurrent.ExecutionException;
import javax.swing.AbstractAction;
import javax.swing.Box;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import uttt.ai.Agent;
import uttt.ai.Difficulty;
import uttt.engine.Game;
import uttt.engine.Move;
import uttt.engine.Player;

/**
 * The playing screen: controls, board and status line, plus the turn logic that connects them.
 *
 * <p>Threading: all fields are touched only on the Swing event thread. When it is the computer's
 * turn, a {@link SwingWorker} searches on a background thread using a <em>copy</em> of the game,
 * then hands the chosen move back to the event thread. Starting a new game cancels that worker
 * and makes any late result ignored, so a stale move can never be applied.
 */
final class GamePanel extends JPanel {

    private static final long serialVersionUID = 1L;

    /** The computer waits at least this long so its moves are easy to follow. */
    private static final long MIN_THINKING_MILLIS = 450;

    private final BoardView boardView = new BoardView();
    private final JLabel statusLabel = new JLabel(" ");
    private final JLabel scoreLabel = new JLabel(" ");
    private final JComboBox<Mode> modeBox = new JComboBox<>(Mode.values());
    private final JComboBox<Difficulty> difficultyBox = new JComboBox<>(Difficulty.values());

    private transient Game game = new Game();
    private transient SwingWorker<Move, Void> computerMove;
    private String hint;
    private int xWins;
    private int oWins;
    private int draws;

    GamePanel() {
        super(new BorderLayout(0, 14));
        setBackground(Theme.BACKGROUND);
        setBorder(new EmptyBorder(14, 18, 14, 18));
        add(createToolbar(), BorderLayout.NORTH);
        add(boardView, BorderLayout.CENTER);
        add(createStatusBar(), BorderLayout.SOUTH);

        difficultyBox.setSelectedItem(Difficulty.MEDIUM);
        modeBox.addActionListener(event -> newGame());
        boardView.onMove(this::playHumanMove);
        registerNewGameShortcut();
        newGame();
    }

    // --- game flow -----------------------------------------------------------------------------

    void newGame() {
        cancelComputerMove();
        game = new Game();
        hint = null;
        boardView.setGame(game);
        difficultyBox.setEnabled(mode().hasComputer());
        advance();
    }

    /** Handles a click on a cell; ignored while the computer is thinking. */
    void playHumanMove(Move move) {
        if (game.isOver() || isComputerTurn()) {
            return;
        }
        if (!game.isLegal(move)) {
            hint = whyIllegal(move);
            updateStatus();
            return;
        }
        hint = null;
        game.play(move);
        advance();
    }

    /** Refreshes the screen after a change and lets the computer move if it is its turn. */
    private void advance() {
        if (game.isOver()) {
            recordResult();
        } else if (isComputerTurn()) {
            startComputerMove();
        }
        boardView.setAcceptingInput(!game.isOver() && !isComputerTurn());
        boardView.repaint();
        updateStatus();
    }

    private void startComputerMove() {
        Game snapshot = game.copy();
        Agent agent = difficulty().createAgent();
        SwingWorker<Move, Void> worker = new SwingWorker<>() {
            @Override
            protected Move doInBackground() throws InterruptedException {
                long start = System.nanoTime();
                Move move = agent.chooseMove(snapshot);
                long remaining = MIN_THINKING_MILLIS - (System.nanoTime() - start) / 1_000_000;
                if (remaining > 0) {
                    Thread.sleep(remaining);
                }
                return move;
            }

            @Override
            protected void done() {
                if (computerMove != this || isCancelled()) {
                    return; // a new game started while this search was running
                }
                computerMove = null;
                try {
                    game.play(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                } catch (ExecutionException e) {
                    throw new IllegalStateException("The computer player failed", e.getCause());
                }
                advance();
            }
        };
        computerMove = worker;
        worker.execute();
    }

    private void cancelComputerMove() {
        if (computerMove != null) {
            computerMove.cancel(true);
            computerMove = null;
        }
    }

    private void recordResult() {
        switch (game.status()) {
            case X_WON:
                xWins++;
                break;
            case O_WON:
                oWins++;
                break;
            default:
                draws++;
                break;
        }
    }

    /** The current game; callers must not modify it. */
    Game game() {
        return game;
    }

    /** Switches mode, which starts a new game. */
    void setMode(Mode mode) {
        modeBox.setSelectedItem(mode);
    }

    String statusText() {
        return statusLabel.getText();
    }

    private boolean isComputerTurn() {
        return mode().isComputer(game.currentPlayer());
    }

    private Mode mode() {
        return (Mode) modeBox.getSelectedItem();
    }

    private Difficulty difficulty() {
        return (Difficulty) difficultyBox.getSelectedItem();
    }

    private String whyIllegal(Move move) {
        if (!game.isPlayable(move.board())) {
            return game.boardStatus(move.board()).isDecided()
                    ? "That board is already decided — pick a highlighted one."
                    : "You must play in the highlighted board.";
        }
        return "That cell is already taken.";
    }

    // --- status line ---------------------------------------------------------------------------

    private void updateStatus() {
        statusLabel.setText(html(describeState()));
        scoreLabel.setText(html(mark(Player.X) + " " + xWins + " &nbsp;·&nbsp; "
                + mark(Player.O) + " " + oWins + " &nbsp;·&nbsp; Draws " + draws));
    }

    private String describeState() {
        Mode mode = mode();
        if (game.isOver()) {
            return game.status().winner()
                    .map(winner -> mark(winner) + " " + (!mode.isSinglePlayer() ? "wins!"
                            : mode.isComputer(winner) ? "The computer wins." : "You win!"))
                    .orElse("It's a draw!");
        }
        if (hint != null) {
            return "<span style='color:" + Theme.hex(Theme.WARNING) + "'>" + hint + "</span>";
        }
        Player player = game.currentPlayer();
        if (mode.isComputer(player)) {
            return "Computer (" + mark(player) + ") is thinking…";
        }
        String where = game.forcedBoard().isPresent()
                ? "play in the highlighted board"
                : "play in any highlighted board";
        String who = mode.isSinglePlayer() ? "Your turn (" + mark(player) + ")" : mark(player) + " to move";
        return who + " — " + where;
    }

    private static String mark(Player player) {
        return "<b style='color:" + Theme.hex(Theme.color(player)) + "'>" + player + "</b>";
    }

    private static String html(String body) {
        return "<html>" + body + "</html>";
    }

    // --- layout --------------------------------------------------------------------------------

    private JComponent createToolbar() {
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        left.setOpaque(false);
        left.add(caption("Mode"));
        left.add(modeBox);
        left.add(Box.createHorizontalStrut(10));
        left.add(caption("Difficulty"));
        left.add(difficultyBox);

        JButton rules = new JButton("How to play");
        rules.addActionListener(event -> showRules());
        JButton newGame = new JButton("New game");
        newGame.setToolTipText("Start a new game (" + shortcutName() + ")");
        newGame.addActionListener(event -> newGame());

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        right.setOpaque(false);
        right.add(rules);
        right.add(newGame);

        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setOpaque(false);
        toolbar.add(left, BorderLayout.WEST);
        toolbar.add(right, BorderLayout.EAST);
        return toolbar;
    }

    private JComponent createStatusBar() {
        statusLabel.setFont(statusLabel.getFont().deriveFont(Font.PLAIN, 16f));
        statusLabel.setForeground(Theme.TEXT);
        scoreLabel.setFont(scoreLabel.getFont().deriveFont(Font.PLAIN, 14f));
        scoreLabel.setForeground(Theme.MUTED);

        JPanel bar = new JPanel(new BorderLayout(12, 0));
        bar.setOpaque(false);
        bar.add(statusLabel, BorderLayout.CENTER);
        bar.add(scoreLabel, BorderLayout.EAST);
        return bar;
    }

    private static JLabel caption(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(Theme.MUTED);
        return label;
    }

    private void registerNewGameShortcut() {
        KeyStroke keyStroke = KeyStroke.getKeyStroke(KeyEvent.VK_N, shortcutModifier());
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(keyStroke, "newGame");
        getActionMap().put("newGame", new AbstractAction() {
            private static final long serialVersionUID = 1L;

            @Override
            public void actionPerformed(ActionEvent event) {
                newGame();
            }
        });
    }

    /** ⌘ on macOS, Ctrl elsewhere. */
    private static int shortcutModifier() {
        return GraphicsEnvironment.isHeadless()
                ? InputEvent.CTRL_DOWN_MASK
                : Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();
    }

    private static String shortcutName() {
        return shortcutModifier() == InputEvent.META_DOWN_MASK ? "⌘N" : "Ctrl+N";
    }

    private void showRules() {
        JLabel rules = new JLabel("""
                <html><body style='width: 380px'>
                <h3>Goal</h3>
                Win three small boards in a row — across, down or diagonally.
                <h3>Turns</h3>
                <ol>
                  <li>X goes first and may play anywhere.</li>
                  <li>The cell you choose sends your opponent to the matching board:
                      play the top-right cell of any board, and they must play in the
                      top-right board. Boards you may play in are highlighted.</li>
                  <li>If that board is already won or full, they may play in any open board.</li>
                </ol>
                <h3>Winning</h3>
                Three in a row wins a small board. A full board without a line counts for
                nobody. If every board is decided and no one has three in a row, the game
                is a draw.
                </body></html>
                """);
        JOptionPane.showMessageDialog(this, rules, "How to play", JOptionPane.PLAIN_MESSAGE);
    }
}
