package frontend.sales;

import frontend.sales.service.SalesBackend;
import java.awt.Dimension;
import java.awt.Toolkit;
import javax.swing.JFrame;

/** Stand-alone window hosting the Sales module (default 1440 × 900, minimum 1100 × 700). */
public class SalesMainWindow extends JFrame {
    public SalesMainWindow(SalesBackend be, String userName, Runnable onLogout) {
        super("Sales Management System – Sales Module");
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        setContentPane(new SalesShell(be, userName, onLogout));
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        setSize(Math.min(1440, screen.width), Math.min(900, screen.height - 40));
        setMinimumSize(new Dimension(1100, 700));
        setLocationRelativeTo(null);
    }
}
