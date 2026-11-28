package uttt;

import java.awt.GraphicsEnvironment;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import uttt.ui.GameWindow;

/** Starts the game. */
public final class Main {

    private Main() {}

    public static void main(String[] args) {
        // Must be set before any AWT class loads to name the app in the macOS menu bar.
        System.setProperty("apple.awt.application.name", GameWindow.TITLE);

        if (GraphicsEnvironment.isHeadless()) {
            System.err.println(GameWindow.TITLE + " needs a graphical desktop to run.");
            System.exit(1);
        }
        SwingUtilities.invokeLater(() -> {
            useNativeLookAndFeel();
            new GameWindow().setVisible(true);
        });
    }

    private static void useNativeLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException e) {
            // Fall back to Swing's default look and feel.
        }
    }
}
