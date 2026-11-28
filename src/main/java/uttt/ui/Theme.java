package uttt.ui;

import java.awt.Color;
import uttt.engine.Player;

/** Colours shared by the board and the surrounding controls. */
final class Theme {

    static final Color BACKGROUND = new Color(0xF4F6FA);
    static final Color TILE = Color.WHITE;
    static final Color TILE_BORDER = new Color(0xDCE1EA);
    static final Color GRID = new Color(0xD3D9E3);
    static final Color LAST_MOVE = new Color(0xFEF3C7);
    static final Color DECIDED_VEIL = new Color(255, 255, 255, 205);
    static final Color TEXT = new Color(0x1F2937);
    static final Color MUTED = new Color(0x6B7280);
    static final Color WARNING = new Color(0xB45309);

    private static final Color X = new Color(0x2563EB);
    private static final Color O = new Color(0xE11D48);
    private static final Color X_TINT = new Color(0xE6EEFE);
    private static final Color O_TINT = new Color(0xFDE7EB);

    private Theme() {}

    static Color color(Player player) {
        return player == Player.X ? X : O;
    }

    /** A light background for the boards the player may move in. */
    static Color tint(Player player) {
        return player == Player.X ? X_TINT : O_TINT;
    }

    static String hex(Color color) {
        return String.format("#%06X", color.getRGB() & 0xFFFFFF);
    }
}
