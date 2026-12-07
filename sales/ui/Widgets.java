package frontend.sales.ui;

import java.awt.*;
import java.awt.geom.Ellipse2D;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.*;
import javax.swing.border.EmptyBorder;

/** Reusable composite widgets: page header, stat card, info card, key/value card, bar chart, qty stepper. */
public final class Widgets {
    private Widgets() {}

    public static JPanel header(String title, String subtitle, Component... actions) {
        JPanel p = new JPanel(new BorderLayout(16, 0));
        p.setOpaque(false);
        JPanel left = new JPanel(new GridLayout(2, 1, 0, 2));
        left.setOpaque(false);
        left.add(Ui.label(title, Theme.bold(24), Theme.TEXT));
        left.add(Ui.label(subtitle, Theme.plain(13), Theme.TEXT2));
        p.add(left, BorderLayout.WEST);
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        right.setOpaque(false);
        for (Component c : actions) right.add(c);
        p.add(right, BorderLayout.EAST);
        return p;
    }

    public static JLabel sectionTitle(String t) { return Ui.label(t, Theme.bold(16), Theme.TEXT); }

    /** Vertical stack that follows the viewport width; used inside scroll panes. */
    public static class VPanel extends JPanel implements Scrollable {
        public VPanel() { setLayout(new BoxLayout(this, BoxLayout.Y_AXIS)); setOpaque(false); }
        public VPanel addFull(JComponent c) { c.setAlignmentX(Component.LEFT_ALIGNMENT); add(c); return this; }
        public VPanel gap(int h) { add(Box.createVerticalStrut(h)); return this; }
        public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 18; }
        public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return 120; }
        public boolean getScrollableTracksViewportWidth() { return true; }
        public boolean getScrollableTracksViewportHeight() { return false; }
    }

    public static class StatCard extends Card {
        private final JLabel value = Ui.label("–", Theme.bold(24), Theme.TEXT);
        private final JLabel desc = Ui.label(" ", Theme.plain(12), Theme.TEXT2);

        public StatCard(Icons.Type icon, Color color, String title) {
            super(new BorderLayout(14, 0), 16);
            JComponent ic = new JComponent() {
                @Override protected void paintComponent(Graphics g0) {
                    Graphics2D g = (Graphics2D) g0.create();
                    g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g.setColor(Theme.alpha(color, 30));
                    g.fill(new Ellipse2D.Double(0, 0, 48, 48));
                    Icons.paint(g, icon, 12, 12, 24, color);
                    g.dispose();
                }
            };
            ic.setPreferredSize(new Dimension(48, 48));
            JPanel iw = new JPanel(new BorderLayout());
            iw.setOpaque(false);
            iw.add(ic, BorderLayout.NORTH);
            JPanel t = new JPanel(new GridLayout(3, 1, 0, 1));
            t.setOpaque(false);
            t.add(Ui.label(title, Theme.bold(13), Theme.TEXT2));
            t.add(value);
            t.add(desc);
            add(iw, BorderLayout.WEST);
            add(t, BorderLayout.CENTER);
        }

        public void set(String v, String d) { value.setText(v); desc.setText(d); }
    }

    /** Card with a grid of "label above value" pairs. */
    public static class InfoCard extends Card {
        private final JPanel grid;
        public InfoCard(String title, int cols) {
            super(new BorderLayout(0, 14), 20);
            if (title != null) add(Ui.label(title, Theme.bold(15), Theme.TEXT), BorderLayout.NORTH);
            grid = new JPanel(new GridLayout(0, cols, 24, 16));
            grid.setOpaque(false);
            add(grid, BorderLayout.CENTER);
        }
        public void set(String... kv) {
            grid.removeAll();
            for (int i = 0; i + 1 < kv.length; i += 2) {
                JPanel cell = new JPanel(new GridLayout(2, 1, 0, 3));
                cell.setOpaque(false);
                cell.add(Ui.label(kv[i], Theme.plain(12), Theme.TEXT2));
                cell.add(Ui.label(kv[i + 1] == null || kv[i + 1].isEmpty() ? "—" : kv[i + 1], Theme.bold(14), Theme.TEXT));
                grid.add(cell);
            }
            grid.revalidate();
            grid.repaint();
        }
    }

    /** Card listing label / value rows (financial summaries). */
    public static class KeyValueCard extends Card {
        private final JPanel rows = new JPanel(new GridLayout(0, 1, 0, 10));
        public KeyValueCard(String title) {
            super(new BorderLayout(0, 14), 20);
            add(Ui.label(title, Theme.bold(15), Theme.TEXT), BorderLayout.NORTH);
            rows.setOpaque(false);
            JPanel w = new JPanel(new BorderLayout());
            w.setOpaque(false);
            w.add(rows, BorderLayout.NORTH);
            add(w, BorderLayout.CENTER);
        }
        public void reset() { rows.removeAll(); }
        public void add(String label, String value, Color c, boolean big) {
            JPanel r = new JPanel(new BorderLayout());
            r.setOpaque(false);
            r.add(Ui.label(label, big ? Theme.bold(14) : Theme.plain(13), big ? Theme.TEXT : Theme.TEXT2), BorderLayout.WEST);
            r.add(Ui.label(value, Theme.bold(big ? 18 : 14), c == null ? Theme.TEXT : c), BorderLayout.EAST);
            rows.add(r);
        }
        public void done() { rows.revalidate(); rows.repaint(); }
    }

    public static class BarChart extends JComponent {
        private List<String> labels = new ArrayList<>();
        private List<Double> values = new ArrayList<>();
        public BarChart() { setPreferredSize(new Dimension(300, 240)); }
        public void set(List<String> l, List<Double> v) { labels = l; values = v; repaint(); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight(), n = values.size();
            double max = 0;
            for (double v : values) max = Math.max(max, v);
            if (n == 0 || max <= 0) {
                g.setFont(Theme.plain(13)); g.setColor(Theme.TEXT2);
                String s = "No sales data for this period";
                g.drawString(s, (w - g.getFontMetrics().stringWidth(s)) / 2, h / 2);
                g.dispose(); return;
            }
            int top = 22, bottom = 26, base = h - bottom;
            g.setColor(Theme.BORDER);
            g.drawLine(0, base, w, base);
            double slot = (double) w / n, bw = Math.min(36, slot * 0.55);
            for (int i = 0; i < n; i++) {
                int bh = (int) ((base - top) * values.get(i) / max);
                int x = (int) (slot * i + (slot - bw) / 2);
                boolean last = i == n - 1;
                g.setColor(last ? Theme.ACCENT : Theme.alpha(Theme.PRIMARY, 90));
                g.fillRoundRect(x, base - bh, (int) bw, Math.max(bh, 2), 8, 8);
                g.setFont(Theme.plain(11)); g.setColor(Theme.TEXT2);
                FontMetrics fm = g.getFontMetrics();
                String lb = labels.get(i);
                g.drawString(lb, (int) (slot * i + (slot - fm.stringWidth(lb)) / 2), h - 8);
                String vs = values.get(i) >= 1000 ? String.format("%.1fk", values.get(i) / 1000) : String.format("%.0f", values.get(i));
                g.setColor(Theme.TEXT);
                g.drawString(vs, (int) (slot * i + (slot - fm.stringWidth(vs)) / 2), base - bh - 5);
            }
            g.dispose();
        }
    }

    /** [-] 3 [+] quantity control with range validation. */
    public static class QtyStepper extends JPanel {
        private final RoundField field = new RoundField(null);
        private int value, min, max;
        private Consumer<Integer> onChange = v -> {};
        private Consumer<String> onInvalid = m -> {};

        public QtyStepper(int value, int min, int max) {
            super(new BorderLayout(4, 0));
            this.value = value; this.min = min; this.max = max;
            setOpaque(false);
            AppButton minus = new AppButton("", Icons.Type.MINUS, AppButton.Kind.SECONDARY).small();
            AppButton plus = new AppButton("", Icons.Type.PLUS, AppButton.Kind.SECONDARY).small();
            field.setHorizontalAlignment(SwingConstants.CENTER);
            field.setPreferredSize(new Dimension(52, 32));
            field.setText(String.valueOf(value));
            add(minus, BorderLayout.WEST);
            add(field, BorderLayout.CENTER);
            add(plus, BorderLayout.EAST);
            minus.addActionListener(e -> { if (this.value > this.min) apply(this.value - 1); });
            plus.addActionListener(e -> apply(this.value + 1));
            field.addActionListener(e -> commit());
            field.addFocusListener(new java.awt.event.FocusAdapter() { @Override public void focusLost(java.awt.event.FocusEvent e) { commit(); } });
            setPreferredSize(new Dimension(128, 32));
        }

        public int getValue() { return value; }
        public void setRange(int min, int max) { this.min = min; this.max = max; }
        public void onChange(Consumer<Integer> c) { onChange = c; }
        public void onInvalid(Consumer<String> c) { onInvalid = c; }

        private void commit() {
            try { apply(Integer.parseInt(field.getText().trim())); }
            catch (NumberFormatException e) { field.setText(String.valueOf(value)); onInvalid.accept("Quantity must be a whole number."); }
        }

        private void apply(int v) {
            if (v < min) { field.setText(String.valueOf(value)); onInvalid.accept("Quantity must be at least " + min + "."); return; }
            if (v > max) { field.setText(String.valueOf(value)); onInvalid.accept("Maximum allowed quantity is " + max + "."); return; }
            boolean changed = v != value;
            value = v;
            field.setText(String.valueOf(v));
            if (changed) onChange.accept(v);
        }
    }

    public static JPanel pad(JComponent c, int t, int l, int b, int r) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(t, l, b, r));
        p.add(c);
        return p;
    }
}
