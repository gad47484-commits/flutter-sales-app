package frontend.sales.ui;

import java.awt.*;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;

/** Rounded text field with placeholder, optional leading icon and invalid state. */
public class RoundField extends JTextField {
    private final String placeholder;
    private final Icons.Type icon;
    private boolean invalid;

    public RoundField(String placeholder, Icons.Type icon) {
        this.placeholder = placeholder;
        this.icon = icon;
        setOpaque(false);
        setFont(Theme.plain(14));
        setForeground(Theme.TEXT);
        setCaretColor(Theme.TEXT);
        setBorder(new EmptyBorder(0, icon != null ? 38 : 12, 0, 12));
        setPreferredSize(new Dimension(180, Theme.FIELD_H));
        setMinimumSize(new Dimension(80, Theme.FIELD_H));
    }

    public RoundField(String placeholder) { this(placeholder, null); }

    public void setInvalid(boolean v) { invalid = v; repaint(); }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight(), arc = Theme.R_CTRL * 2;
        g.setColor(isEnabled() ? Color.WHITE : new Color(0xF0F3F5));
        g.fillRoundRect(0, 0, w - 1, h - 1, arc, arc);
        super.paintComponent(g0);
        if (getText().isEmpty() && placeholder != null) {
            g.setFont(getFont());
            g.setColor(new Color(0xA3AFB8));
            FontMetrics fm = g.getFontMetrics();
            g.drawString(placeholder, getInsets().left, (h - fm.getHeight()) / 2 + fm.getAscent());
        }
        if (icon != null) Icons.paint(g, icon, 12, (h - 18) / 2, 18, Theme.TEXT2);
        g.setStroke(new BasicStroke(hasFocus() || invalid ? 1.6f : 1f));
        g.setColor(invalid ? Theme.DANGER : hasFocus() ? Theme.ACCENT : Theme.BORDER);
        g.drawRoundRect(0, 0, w - 1, h - 1, arc, arc);
        g.dispose();
    }
}
