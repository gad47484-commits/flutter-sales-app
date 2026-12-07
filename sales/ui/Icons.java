package frontend.sales.ui;

import java.awt.*;
import java.awt.geom.*;
import javax.swing.Icon;

/** Vector line icons (24x24 grid), drawn with Java2D so no external icon library is needed. */
public final class Icons {
    private Icons() {}

    public enum Type { DASHBOARD, CART, RECEIPT, USERS, WALLET, RETURN, SEARCH, SETTINGS, BELL, LOGOUT, PLUS,
        REFRESH, TRASH, CHECK, USER, BACK, PRINT, CLOCK, BOX, CHEVRON, MINUS, EYE, EDIT, ALERT }

    public static Icon of(Type t, int size, Color c) {
        return new Icon() {
            public void paintIcon(Component comp, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
                g2.translate(x, y);
                g2.scale(size / 24.0, size / 24.0);
                g2.setColor(c);
                g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                draw(g2, t);
                g2.dispose();
            }
            public int getIconWidth() { return size; }
            public int getIconHeight() { return size; }
        };
    }

    public static void paint(Graphics2D g, Type t, int x, int y, int size, Color c) {
        of(t, size, c).paintIcon(null, g, x, y);
    }

    private static void poly(Graphics2D g, double... p) {
        Path2D.Double path = new Path2D.Double();
        path.moveTo(p[0], p[1]);
        for (int i = 2; i < p.length; i += 2) path.lineTo(p[i], p[i + 1]);
        g.draw(path);
    }

    private static void line(Graphics2D g, double a, double b, double c, double d) { g.draw(new Line2D.Double(a, b, c, d)); }

    private static void draw(Graphics2D g, Type t) {
        switch (t) {
            case DASHBOARD:
                g.draw(new RoundRectangle2D.Double(3, 3, 7, 9, 2, 2)); g.draw(new RoundRectangle2D.Double(14, 3, 7, 5, 2, 2));
                g.draw(new RoundRectangle2D.Double(14, 12, 7, 9, 2, 2)); g.draw(new RoundRectangle2D.Double(3, 16, 7, 5, 2, 2));
                break;
            case CART:
                poly(g, 1.5, 3, 4.5, 3, 7, 15, 19, 15, 21, 6, 5, 6);
                g.fill(new Ellipse2D.Double(7.5, 18.5, 3, 3)); g.fill(new Ellipse2D.Double(15.5, 18.5, 3, 3));
                break;
            case RECEIPT:
                poly(g, 5, 2, 19, 2, 19, 22, 16.5, 20, 14, 22, 11.5, 20, 9, 22, 5, 20, 5, 2);
                line(g, 9, 8, 15, 8); line(g, 9, 12, 15, 12);
                break;
            case USERS:
                g.draw(new Ellipse2D.Double(5.5, 3.5, 7, 7));
                Path2D.Double b = new Path2D.Double(); b.moveTo(2.5, 21); b.quadTo(2.5, 14, 9, 14); b.quadTo(15.5, 14, 15.5, 21); g.draw(b);
                g.draw(new Arc2D.Double(13, 4, 6, 6, 90, -180, Arc2D.OPEN));
                Path2D.Double b2 = new Path2D.Double(); b2.moveTo(18, 14.3); b2.quadTo(21.5, 15, 21.5, 20); g.draw(b2);
                break;
            case WALLET:
                g.draw(new RoundRectangle2D.Double(2.5, 5.5, 19, 15, 3, 3)); line(g, 2.5, 10, 21.5, 10);
                g.fill(new Ellipse2D.Double(15.5, 13.5, 3, 3));
                break;
            case RETURN:
                g.draw(new Arc2D.Double(4, 4, 16, 16, 45, 270, Arc2D.OPEN)); poly(g, 17.7, 2.5, 17.7, 6.3, 13.9, 6.3);
                break;
            case REFRESH:
                g.draw(new Arc2D.Double(4, 4, 16, 16, 135, 270, Arc2D.OPEN)); poly(g, 6.3, 2.5, 6.3, 6.3, 10.1, 6.3);
                break;
            case SEARCH:
                g.draw(new Ellipse2D.Double(3, 3, 13, 13)); line(g, 14.5, 14.5, 21, 21);
                break;
            case SETTINGS:
                g.draw(new Ellipse2D.Double(8.5, 8.5, 7, 7)); g.draw(new Ellipse2D.Double(4.5, 4.5, 15, 15));
                for (int i = 0; i < 8; i++) { double a = Math.PI / 4 * i; line(g, 12 + 7.5 * Math.cos(a), 12 + 7.5 * Math.sin(a), 12 + 10 * Math.cos(a), 12 + 10 * Math.sin(a)); }
                break;
            case BELL:
                Path2D.Double p = new Path2D.Double(); p.moveTo(6, 17); p.lineTo(6, 10); p.curveTo(6, 3, 18, 3, 18, 10); p.lineTo(18, 17); p.lineTo(20, 19); p.lineTo(4, 19); p.closePath(); g.draw(p);
                line(g, 10, 21.5, 14, 21.5);
                break;
            case LOGOUT:
                poly(g, 9, 3, 5, 3, 3, 5, 3, 19, 5, 21, 9, 21); line(g, 9.5, 12, 21, 12); poly(g, 16, 7, 21, 12, 16, 17);
                break;
            case PLUS: line(g, 12, 5, 12, 19); line(g, 5, 12, 19, 12); break;
            case MINUS: line(g, 5, 12, 19, 12); break;
            case TRASH:
                line(g, 4, 6, 20, 6); poly(g, 6, 6, 7, 21, 17, 21, 18, 6); line(g, 9, 3, 15, 3); line(g, 10, 10, 10, 17); line(g, 14, 10, 14, 17);
                break;
            case CHECK: poly(g, 4, 12.5, 9.5, 18, 20, 6.5); break;
            case USER:
                g.draw(new Ellipse2D.Double(7.5, 3, 9, 9));
                Path2D.Double u = new Path2D.Double(); u.moveTo(4, 21); u.quadTo(4, 14, 12, 14); u.quadTo(20, 14, 20, 21); g.draw(u);
                break;
            case BACK: poly(g, 15, 5, 8, 12, 15, 19); break;
            case CHEVRON: poly(g, 6, 9, 12, 15, 18, 9); break;
            case PRINT:
                g.draw(new RoundRectangle2D.Double(3, 8, 18, 9, 2, 2)); g.draw(new Rectangle2D.Double(7, 3, 10, 5)); g.draw(new Rectangle2D.Double(7, 14, 10, 7));
                break;
            case CLOCK: g.draw(new Ellipse2D.Double(3, 3, 18, 18)); poly(g, 12, 7, 12, 12, 16, 14); break;
            case BOX:
                poly(g, 3, 7, 12, 3, 21, 7, 21, 17, 12, 21, 3, 17, 3, 7); poly(g, 3, 7, 12, 11, 21, 7); line(g, 12, 11, 12, 21);
                break;
            case EYE:
                Path2D.Double e = new Path2D.Double(); e.moveTo(2, 12); e.curveTo(6, 5, 18, 5, 22, 12); e.curveTo(18, 19, 6, 19, 2, 12); g.draw(e);
                g.draw(new Ellipse2D.Double(9, 9, 6, 6));
                break;
            case EDIT: poly(g, 4, 20, 4, 16, 16, 4, 20, 8, 8, 20, 4, 20); break;
            case ALERT: poly(g, 12, 3, 22, 20, 2, 20, 12, 3); line(g, 12, 10, 12, 14); g.fill(new Ellipse2D.Double(11, 16, 2, 2)); break;
            default: break;
        }
    }
}
