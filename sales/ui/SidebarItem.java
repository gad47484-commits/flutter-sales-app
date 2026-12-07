package frontend.sales.ui;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JButton;

/** Sidebar navigation entry: icon + label, accent bar and lighter background when active. */
public class SidebarItem extends JButton {
    private final Icons.Type icon;
    private boolean active, hover;

    public SidebarItem(String text, Icons.Type icon) {
        super(text);
        this.icon = icon;
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setHorizontalAlignment(LEFT);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setPreferredSize(new Dimension(Theme.SIDEBAR_W, 46));
        setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
            @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
        });
    }

    public void setActive(boolean a) { active = a; repaint(); }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight();
        if (active || hover) {
            g.setColor(active ? Theme.SIDEBAR_ACTIVE : Theme.SIDEBAR_HOVER);
            g.fillRoundRect(10, 2, w - 20, h - 4, 12, 12);
        }
        if (active) { g.setColor(Theme.ACCENT); g.fillRoundRect(0, 10, 4, h - 20, 4, 4); }
        Color fg = active ? Color.WHITE : new Color(0xB4CBD1);
        Icons.paint(g, icon, 26, (h - 20) / 2, 20, active ? new Color(0x4FD6C4) : fg);
        g.setFont(active ? Theme.bold(14) : Theme.plain(14));
        g.setColor(fg);
        FontMetrics fm = g.getFontMetrics();
        g.drawString(getText(), 58, (h - fm.getHeight()) / 2 + fm.getAscent());
        g.dispose();
    }
}
