package uttt.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

import java.awt.Graphics2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.Random;
import org.junit.jupiter.api.Test;
import uttt.engine.Game;
import uttt.engine.Move;
import uttt.engine.Player;

class BoardViewTest {

    private static final int SIZE = 620;

    @Test
    void paintsGamesFromStartToFinish() {
        Random random = new Random(3);
        for (int i = 0; i < 20; i++) {
            Game game = new Game();
            assertDoesNotThrow(() -> render(game));
            while (!game.isOver()) {
                var moves = game.legalMoves();
                game.play(moves.get(random.nextInt(moves.size())));
                if (game.moveCount() % 10 == 0) {
                    assertDoesNotThrow(() -> render(game));
                }
            }
            assertDoesNotThrow(() -> render(game));
        }
    }

    @Test
    void drawsTheWinnersMarkAcrossAWonBoard() {
        Game game = Game.fromGrid("""
                . . . | . . . | . . .
                . . . | . . . | . . .
                . . . | . . . | . . .
                ------+-------+------
                . . . | X . . | . . .
                . . . | . X . | . . .
                . . . | . . X | . . .
                ------+-------+------
                . . . | . . . | . . .
                . . . | . . . | . . .
                . . . | . . . | . . .
                """, Player.O);

        BufferedImage image = render(game);

        Rectangle2D tile = new BoardGeometry(SIZE, SIZE).tileBounds(4);
        int centre = image.getRGB((int) tile.getCenterX(), (int) tile.getCenterY()) & 0xFFFFFF;
        assertEquals(Theme.color(Player.X).getRGB() & 0xFFFFFF, centre);
    }

    @Test
    void highlightsOnlyTheBoardsThePlayerMayUse() {
        Game game = new Game();
        game.play(Move.of(0, 4)); // O is sent to board 4

        BufferedImage image = render(game);

        BoardGeometry geometry = new BoardGeometry(SIZE, SIZE);
        assertEquals(Theme.tint(Player.O).getRGB(), pixelInsideTile(image, geometry, 4));
        assertEquals(Theme.TILE.getRGB(), pixelInsideTile(image, geometry, 5));
    }

    /** A pixel in the tile's padding, clear of grid lines and marks. */
    private static int pixelInsideTile(BufferedImage image, BoardGeometry geometry, int board) {
        Rectangle2D tile = geometry.tileBounds(board);
        return image.getRGB((int) (tile.getX() + tile.getWidth() * 0.5), (int) (tile.getY() + 8));
    }

    private static BufferedImage render(Game game) {
        BoardView view = new BoardView();
        view.setGame(game);
        view.setSize(SIZE, SIZE);
        BufferedImage image = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        try {
            view.paint(g);
        } finally {
            g.dispose();
        }
        return image;
    }
}
