package uttt.ui;

import java.awt.Dimension;
import java.awt.Taskbar;
import javax.swing.JFrame;

/** The main application window. Create and show it on the Swing event thread. */
public final class GameWindow extends JFrame {

    private static final long serialVersionUID = 1L;

    public static final String TITLE = "Ultimate Tic-Tac-Toe";

    public GameWindow() {
        super(TITLE);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setIconImages(AppIcon.images());
        setTaskbarIcon();
        setContentPane(new GamePanel());
        pack();
        setMinimumSize(new Dimension(680, 640));
        setLocationRelativeTo(null);
    }

    /** Shows the icon in the macOS Dock too; ignored where the platform does not support it. */
    private static void setTaskbarIcon() {
        try {
            if (Taskbar.isTaskbarSupported() && Taskbar.getTaskbar().isSupported(Taskbar.Feature.ICON_IMAGE)) {
                Taskbar.getTaskbar().setIconImage(AppIcon.render(256));
            }
        } catch (UnsupportedOperationException | SecurityException e) {
            // purely cosmetic
        }
    }
}
