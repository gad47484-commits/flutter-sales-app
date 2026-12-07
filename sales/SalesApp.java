package frontend.sales;

import frontend.sales.service.Backends;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** Stand-alone launcher for the Sales front-end (also usable as a reference for opening it from the main app). */
public final class SalesApp {
    private SalesApp() {}

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try { UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName()); } catch (Exception ignored) { }
            String user = System.getProperty("user.name", "Sales");
            user = user.isEmpty() ? "Sales" : Character.toUpperCase(user.charAt(0)) + user.substring(1);
            SalesMainWindow w = new SalesMainWindow(Backends.create(), user, null);
            w.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            w.setVisible(true);
        });
    }
}
