package frontend.sales.ui;

import java.awt.*;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;

/** White rounded card with a soft shadow. */
public class Card extends JPanel {
    public Card(LayoutManager lm, int pad) {
        super(lm);
        setOpaque(false);
        setBorder(new EmptyBorder(pad, pad, pad + 3, pad));
    }

    public Card(int pad) { this(new BorderLayout(), pad); }

    @Override protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight() - 3, arc = Theme.R_CARD * 2;
        g.setColor(new Color(18, 59, 70, 10));
        g.fillRoundRect(1, 3, w - 2, h, arc, arc);
        g.setColor(Theme.CARD);
        g.fillRoundRect(0, 0, w - 1, h, arc, arc);
        g.setColor(Theme.BORDER);
        g.drawRoundRect(0, 0, w - 1, h, arc, arc);
        g.dispose();
    }
}
