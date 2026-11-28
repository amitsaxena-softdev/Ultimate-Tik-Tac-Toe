package uttt.ui;

import java.awt.geom.Rectangle2D;
import java.util.Optional;
import uttt.engine.Move;

/**
 * Where everything sits on screen for a component of a given size: nine square tiles separated
 * by gaps, each holding a 3×3 grid of cells. Kept free of Swing so it can be unit-tested.
 */
final class BoardGeometry {

    private static final double MARGIN = 4;

    private final double originX;
    private final double originY;
    private final double size;
    private final double gap;
    private final double tileSize;
    private final double padding;
    private final double cellSize;

    BoardGeometry(int width, int height) {
        size = Math.max(0, Math.min(width, height) - 2 * MARGIN);
        gap = size * 0.025;
        tileSize = (size - 2 * gap) / 3;
        padding = tileSize * 0.06;
        cellSize = (tileSize - 2 * padding) / 3;
        originX = (width - size) / 2;
        originY = (height - size) / 2;
    }

    double tileSize() {
        return tileSize;
    }

    double cellSize() {
        return cellSize;
    }

    Rectangle2D tileBounds(int board) {
        double x = originX + (board % 3) * (tileSize + gap);
        double y = originY + (board / 3) * (tileSize + gap);
        return new Rectangle2D.Double(x, y, tileSize, tileSize);
    }

    Rectangle2D cellBounds(int board, int cell) {
        Rectangle2D tile = tileBounds(board);
        double x = tile.getX() + padding + (cell % 3) * cellSize;
        double y = tile.getY() + padding + (cell / 3) * cellSize;
        return new Rectangle2D.Double(x, y, cellSize, cellSize);
    }

    /** The cell under a point, or empty for gaps, padding and anything outside the board. */
    Optional<Move> moveAt(double x, double y) {
        for (int board = 0; board < 9; board++) {
            if (tileBounds(board).contains(x, y)) {
                for (int cell = 0; cell < 9; cell++) {
                    if (cellBounds(board, cell).contains(x, y)) {
                        return Optional.of(Move.of(board, cell));
                    }
                }
                return Optional.empty();
            }
        }
        return Optional.empty();
    }
}
