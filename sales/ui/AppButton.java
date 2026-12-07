package frontend.sales.ui;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JButton;

/** Custom-painted rounded button (primary / secondary / danger / ghost / chip). */
public class AppButton extends JButton {
    public enum Kind { PRIMARY, SECONDARY, DANGER, GHOST, CHIP }

    private final Kind kind;
    private final Icons.Type icon;
    private boolean hover, small, chipSelected;

    public AppButton(String text, Icons.Type icon, Kind kind) {
        super(text);
        this.kind = kind;
        this.icon = icon;
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setFont(Theme.bold(13));
        addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
            @Override public void mouseExited(MouseEvent e) { hover = false; repaint(); }
        });
    }

    public AppButton small() { small = true; setFont(Theme.bold(12)); return this; }

    public void setChipSelected(boolean s) { chipSelected = s; repaint(); }

    private int height() { return kind == Kind.CHIP ? 34 : small ? 32 : Theme.BTN_H; }

    @Override public Dimension getPreferredSize() {
        FontMetrics fm = getFontMetrics(getFont());
        int h = height();
        String t = getText() == null ? "" : getText();
        if (t.isEmpty()) return new Dimension(h, h);
        int w = fm.stringWidth(t) + (small || kind == Kind.CHIP ? 26 : 38) + (icon != null ? (small ? 20 : 26) : 0);
        return new Dimension(w, h);
    }

    @Override public Dimension getMinimumSize() { return getPreferredSize(); }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight();
        Color bg = null, fg = Theme.TEXT, border = null;
        switch (kind) {
            case PRIMARY: bg = hover ? Theme.ACCENT.darker() : Theme.ACCENT; fg = Color.WHITE; break;
            case DANGER: bg = hover ? Theme.DANGER.darker() : Theme.DANGER; fg = Color.WHITE; break;
            case SECONDARY: bg = hover ? Theme.BG : Color.WHITE; border = Theme.BORDER; break;
            case GHOST: bg = hover ? Theme.alpha(Theme.ACCENT, 28) : null; fg = Theme.ACCENT; break;
            case CHIP:
                bg = chipSelected ? Theme.ACCENT : (hover ? Theme.BG : Color.WHITE);
                fg = chipSelected ? Color.WHITE : Theme.TEXT; border = chipSelected ? Theme.ACCENT : Theme.BORDER; break;
        }
        if (!isEnabled()) { bg = kind == Kind.GHOST ? null : new Color(0xE9EEF1); fg = new Color(0xA6B2BA); border = null; }
        int arc = kind == Kind.CHIP ? h : Theme.R_CTRL * 2;
        if (bg != null) { g.setColor(bg); g.fillRoundRect(0, 0, w - 1, h - 1, arc, arc); }
        if (border != null) { g.setColor(border); g.drawRoundRect(0, 0, w - 1, h - 1, arc, arc); }
        FontMetrics fm = g.getFontMetrics(getFont());
        g.setFont(getFont());
        String t = getText() == null ? "" : getText();
        int is = small ? 14 : 18, tw = fm.stringWidth(t);
        int total = tw + (icon != null ? is + (tw > 0 ? 8 : 0) : 0);
        int x = (w - total) / 2;
        if (icon != null) { Icons.paint(g, icon, x, (h - is) / 2, is, fg); x += is + (tw > 0 ? 8 : 0); }
        g.setColor(fg);
        g.drawString(t, x, (h - fm.getHeight()) / 2 + fm.getAscent());
        g.dispose();
    }
}
