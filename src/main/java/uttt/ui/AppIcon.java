package uttt.ui;

import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.List;
import uttt.engine.Player;

/** The application icon, drawn in code so the project ships without image assets. */
final class AppIcon {

    private AppIcon() {}

    static List<Image> images() {
        return List.of(render(16), render(32), render(64), render(128), render(256));
    }

    static BufferedImage render(int size) {
        BufferedImage image = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            double pad = size * 0.04;
            double box = size - 2 * pad;
            g.setColor(Theme.TILE);
            g.fill(new RoundRectangle2D.Double(pad, pad, box, box, size * 0.24, size * 0.24));

            double cell = box / 3;
            g.setColor(Theme.GRID);
            g.setStroke(new BasicStroke((float) (size * 0.035), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (int i = 1; i <= 2; i++) {
                double at = pad + i * cell;
                g.draw(new Line2D.Double(at, pad + cell * 0.25, at, pad + box - cell * 0.25));
                g.draw(new Line2D.Double(pad + cell * 0.25, at, pad + box - cell * 0.25, at));
            }

            g.setStroke(new BasicStroke((float) (size * 0.07), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            double inset = cell * 0.24;
            for (int i = 0; i < 3; i++) {
                double x = pad + i * cell + inset;
                double y = pad + i * cell + inset;
                double w = cell - 2 * inset;
                if (i == 1) {
                    g.setColor(Theme.color(Player.O));
                    g.draw(new Ellipse2D.Double(x, y, w, w));
                } else {
                    g.setColor(Theme.color(Player.X));
                    g.draw(new Line2D.Double(x, y, x + w, y + w));
                    g.draw(new Line2D.Double(x + w, y, x, y + w));
                }
            }
        } finally {
            g.dispose();
        }
        return image;
    }
}
