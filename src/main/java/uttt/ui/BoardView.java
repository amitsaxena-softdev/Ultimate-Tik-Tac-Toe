package uttt.ui;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import uttt.engine.Game;
import uttt.engine.Move;
import uttt.engine.Player;
import uttt.engine.Status;

/**
 * Draws the board and reports clicked cells. It only reads the {@link Game}; deciding whether a
 * click is allowed is up to the listener.
 */
final class BoardView extends JPanel {

    private static final long serialVersionUID = 1L;

    private transient Game game = new Game();
    private transient Consumer<Move> moveListener = move -> {};
    private transient Move hovered;
    private boolean acceptingInput = true;

    BoardView() {
        setPreferredSize(new Dimension(620, 620));
        setBackground(Theme.BACKGROUND);
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent event) {
                updateHover(event.getX(), event.getY());
            }

            @Override
            public void mouseExited(MouseEvent event) {
                setHovered(null);
            }

            @Override
            public void mouseReleased(MouseEvent event) {
                if (SwingUtilities.isLeftMouseButton(event)) {
                    geometry().moveAt(event.getX(), event.getY()).ifPresent(moveListener);
                }
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    void setGame(Game game) {
        this.game = Objects.requireNonNull(game, "game");
        setHovered(null);
        repaint();
    }

    void onMove(Consumer<Move> listener) {
        this.moveListener = Objects.requireNonNull(listener, "listener");
    }

    /** Enables or disables the hover preview, e.g. while the computer is thinking. */
    void setAcceptingInput(boolean acceptingInput) {
        this.acceptingInput = acceptingInput;
        if (!acceptingInput) {
            setHovered(null);
        }
    }

    private BoardGeometry geometry() {
        return new BoardGeometry(getWidth(), getHeight());
    }

    private void updateHover(int x, int y) {
        Move move = acceptingInput ? geometry().moveAt(x, y).filter(game::isLegal).orElse(null) : null;
        setHovered(move);
    }

    private void setHovered(Move move) {
        if (!Objects.equals(move, hovered)) {
            hovered = move;
            setCursor(Cursor.getPredefinedCursor(move == null ? Cursor.DEFAULT_CURSOR : Cursor.HAND_CURSOR));
            repaint();
        }
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            BoardGeometry geometry = geometry();
            for (int board = 0; board < 9; board++) {
                paintBoard(g, geometry, board);
            }
            paintWinningLine(g, geometry);
        } finally {
            g.dispose();
        }
    }

    private void paintBoard(Graphics2D g, BoardGeometry geometry, int board) {
        Rectangle2D tile = geometry.tileBounds(board);
        Shape tileShape = rounded(tile, tile.getWidth() * 0.08);
        boolean playable = game.isPlayable(board);
        Player toMove = game.currentPlayer();

        g.setColor(playable ? Theme.tint(toMove) : Theme.TILE);
        g.fill(tileShape);
        g.setColor(playable ? Theme.color(toMove) : Theme.TILE_BORDER);
        g.setStroke(new BasicStroke(playable ? (float) Math.max(2, geometry.cellSize() * 0.05) : 1f));
        g.draw(tileShape);

        game.lastMove().filter(move -> move.board() == board).ifPresent(move -> {
            Rectangle2D cell = inset(geometry.cellBounds(board, move.cell()), geometry.cellSize() * 0.06);
            g.setColor(Theme.LAST_MOVE);
            g.fill(rounded(cell, geometry.cellSize() * 0.2));
        });

        paintGrid(g, geometry, board);

        for (int cell = 0; cell < 9; cell++) {
            Rectangle2D bounds = geometry.cellBounds(board, cell);
            game.owner(board, cell).ifPresent(owner -> paintMark(g, owner, bounds, 0.24, 0.11, 1f));
        }
        if (hovered != null && hovered.board() == board) {
            paintMark(g, toMove, geometry.cellBounds(board, hovered.cell()), 0.24, 0.11, 0.3f);
        }

        Status status = game.boardStatus(board);
        if (status.isDecided()) {
            g.setColor(Theme.DECIDED_VEIL);
            g.fill(tileShape);
            status.winner().ifPresentOrElse(
                    winner -> paintMark(g, winner, tile, 0.17, 0.075, 1f),
                    () -> paintCentredText(g, "draw", tile, Theme.MUTED));
        }
    }

    private static void paintGrid(Graphics2D g, BoardGeometry geometry, int board) {
        Rectangle2D first = geometry.cellBounds(board, 0);
        Rectangle2D last = geometry.cellBounds(board, 8);
        double cell = geometry.cellSize();
        double trim = cell * 0.08;
        g.setColor(Theme.GRID);
        g.setStroke(new BasicStroke((float) Math.max(1, cell * 0.04), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 1; i <= 2; i++) {
            double x = first.getX() + i * cell;
            double y = first.getY() + i * cell;
            g.draw(new Line2D.Double(x, first.getY() + trim, x, last.getMaxY() - trim));
            g.draw(new Line2D.Double(first.getX() + trim, y, last.getMaxX() - trim, y));
        }
    }

    /** Draws an X or O inside {@code box}; sizes are fractions of the box. */
    private static void paintMark(
            Graphics2D g, Player player, Rectangle2D box, double insetRatio, double strokeRatio, float alpha) {
        double size = Math.min(box.getWidth(), box.getHeight());
        double inset = size * insetRatio;
        double left = box.getX() + inset;
        double top = box.getY() + inset;
        double right = box.getMaxX() - inset;
        double bottom = box.getMaxY() - inset;

        Composite previous = g.getComposite();
        g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, alpha));
        g.setColor(Theme.color(player));
        g.setStroke(new BasicStroke((float) (size * strokeRatio), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        if (player == Player.X) {
            g.draw(new Line2D.Double(left, top, right, bottom));
            g.draw(new Line2D.Double(right, top, left, bottom));
        } else {
            g.draw(new Ellipse2D.Double(left, top, right - left, bottom - top));
        }
        g.setComposite(previous);
    }

    /** Strikes through the three boards that won the game. */
    private void paintWinningLine(Graphics2D g, BoardGeometry geometry) {
        List<Integer> line = game.winningLine();
        Player winner = game.status().winner().orElse(null);
        if (line.isEmpty() || winner == null) {
            return;
        }
        Rectangle2D from = geometry.tileBounds(line.get(0));
        Rectangle2D to = geometry.tileBounds(line.get(2));
        double x0 = from.getCenterX();
        double y0 = from.getCenterY();
        double x1 = to.getCenterX();
        double y1 = to.getCenterY();
        double extend = geometry.tileSize() * 0.32 / Math.hypot(x1 - x0, y1 - y0);
        double dx = (x1 - x0) * extend;
        double dy = (y1 - y0) * extend;

        Color color = Theme.color(winner);
        g.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 220));
        g.setStroke(new BasicStroke(
                (float) (geometry.tileSize() * 0.07), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(new Line2D.Double(x0 - dx, y0 - dy, x1 + dx, y1 + dy));
    }

    private static void paintCentredText(Graphics2D g, String text, Rectangle2D box, Color color) {
        g.setFont(g.getFont().deriveFont(Font.BOLD, (float) (box.getHeight() * 0.16)));
        FontMetrics metrics = g.getFontMetrics();
        float x = (float) (box.getCenterX() - metrics.stringWidth(text) / 2.0);
        float y = (float) (box.getCenterY() + (metrics.getAscent() - metrics.getDescent()) / 2.0);
        g.setColor(color);
        g.drawString(text, x, y);
    }

    private static Shape rounded(Rectangle2D box, double arc) {
        return new RoundRectangle2D.Double(box.getX(), box.getY(), box.getWidth(), box.getHeight(), arc, arc);
    }

    private static Rectangle2D inset(Rectangle2D box, double amount) {
        return new Rectangle2D.Double(
                box.getX() + amount, box.getY() + amount, box.getWidth() - 2 * amount, box.getHeight() - 2 * amount);
    }
}
