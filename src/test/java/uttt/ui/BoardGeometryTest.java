package uttt.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.geom.Rectangle2D;
import java.util.Optional;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import uttt.engine.Move;

class BoardGeometryTest {

    @ParameterizedTest(name = "{0}×{1}")
    @CsvSource({"620, 620", "900, 500", "400, 700"})
    void mapsTheCentreOfEveryCellBackToItsMove(int width, int height) {
        BoardGeometry geometry = new BoardGeometry(width, height);
        for (int board = 0; board < 9; board++) {
            for (int cell = 0; cell < 9; cell++) {
                Rectangle2D bounds = geometry.cellBounds(board, cell);
                assertEquals(Optional.of(Move.of(board, cell)),
                        geometry.moveAt(bounds.getCenterX(), bounds.getCenterY()));
            }
        }
    }

    @ParameterizedTest(name = "{0}×{1}")
    @CsvSource({"620, 620", "900, 500"})
    void keepsTheBoardSquareCentredAndInside(int width, int height) {
        BoardGeometry geometry = new BoardGeometry(width, height);
        Rectangle2D first = geometry.tileBounds(0);
        Rectangle2D last = geometry.tileBounds(8);

        assertEquals(last.getMaxX() - first.getX(), last.getMaxY() - first.getY(), 1e-9);
        assertEquals(width - last.getMaxX(), first.getX(), 1e-9);
        assertEquals(height - last.getMaxY(), first.getY(), 1e-9);
        assertTrue(first.getX() >= 0 && first.getY() >= 0);
    }

    @ParameterizedTest(name = "{0}×{1}")
    @CsvSource({"620, 620"})
    void ignoresGapsAndPointsOutsideTheBoard(int width, int height) {
        BoardGeometry geometry = new BoardGeometry(width, height);
        Rectangle2D left = geometry.tileBounds(0);
        Rectangle2D right = geometry.tileBounds(1);
        double gapX = (left.getMaxX() + right.getX()) / 2;

        assertEquals(Optional.empty(), geometry.moveAt(gapX, left.getCenterY()));
        assertEquals(Optional.empty(), geometry.moveAt(-1, -1));
        assertEquals(Optional.empty(), geometry.moveAt(width + 1, height / 2.0));
        assertFalse(left.intersects(right));
    }
}
