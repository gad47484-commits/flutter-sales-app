package frontend.sales.ui;

import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.ComboPopup;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/** Small factory helpers for consistent controls. */
public final class Ui {
    private Ui() {}

    public static JLabel label(String text, Font f, Color c) {
        JLabel l = new JLabel(text);
        l.setFont(f);
        l.setForeground(c);
        return l;
    }

    public static AppButton primary(String t, Icons.Type i) { return new AppButton(t, i, AppButton.Kind.PRIMARY); }
    public static AppButton secondary(String t, Icons.Type i) { return new AppButton(t, i, AppButton.Kind.SECONDARY); }
    public static AppButton danger(String t, Icons.Type i) { return new AppButton(t, i, AppButton.Kind.DANGER); }
    public static AppButton ghost(String t, Icons.Type i) { return new AppButton(t, i, AppButton.Kind.GHOST); }

    public static JPanel labeled(String caption, JComponent c) {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setOpaque(false);
        p.add(label(caption, Theme.bold(12), Theme.TEXT2), BorderLayout.NORTH);
        p.add(c, BorderLayout.CENTER);
        return p;
    }

    public static JPanel row(int gap, Component... cs) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, gap, 0));
        p.setOpaque(false);
        for (Component c : cs) p.add(c);
        return p;
    }

    /** One row of components sharing the width according to weights. */
    public static JPanel gridRow(int gap, double[] weights, Component... cs) {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL;
        g.anchor = GridBagConstraints.SOUTH;
        for (int i = 0; i < cs.length; i++) {
            g.gridx = i;
            g.weightx = weights[i];
            g.insets = new Insets(0, i == 0 ? 0 : gap, 0, 0);
            p.add(cs[i], g);
        }
        return p;
    }

    public static void onChange(javax.swing.text.JTextComponent f, Runnable r) {
        f.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { r.run(); }
            public void removeUpdate(DocumentEvent e) { r.run(); }
            public void changedUpdate(DocumentEvent e) { r.run(); }
        });
    }

    /** Debounced change listener so typing doesn't fire a backend call per keystroke. */
    public static void onChangeDebounced(javax.swing.text.JTextComponent f, int ms, Runnable r) {
        Timer t = new Timer(ms, e -> r.run());
        t.setRepeats(false);
        onChange(f, t::restart);
    }

    public static RoundField dateField() { return new RoundField("YYYY-MM-DD", Icons.Type.CLOCK); }

    /** Parses an ISO date; empty -> null; invalid -> null and the field is flagged. */
    public static LocalDate parseDate(RoundField f) {
        String s = f.getText().trim();
        f.setInvalid(false);
        if (s.isEmpty()) return null;
        try { return LocalDate.parse(s); } catch (DateTimeParseException e) { f.setInvalid(true); return null; }
    }

    public static double parseMoney(String s) throws NumberFormatException {
        return Double.parseDouble(s.trim().replace(",", ""));
    }

    public static <T> JComboBox<T> combo(T[] items) {
        JComboBox<T> c = new JComboBox<T>(items) {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(isEnabled() ? Color.WHITE : new Color(0xF0F3F5));
                g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
                g.dispose();
                super.paintComponent(g0);
            }
            @Override protected void paintBorder(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(hasFocus() ? Theme.ACCENT : Theme.BORDER);
                g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
                g.dispose();
            }
        };
        c.setUI(new BasicComboBoxUI() {
            @Override protected JButton createArrowButton() {
                JButton b = new JButton(Icons.of(Icons.Type.CHEVRON, 14, Theme.TEXT2));
                b.setBorder(new EmptyBorder(0, 6, 0, 10));
                b.setContentAreaFilled(false);
                b.setFocusPainted(false);
                return b;
            }
            @Override public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) {}
        });
        c.setOpaque(false);
        c.setFont(Theme.plain(14));
        c.setForeground(Theme.TEXT);
        c.setBorder(new EmptyBorder(0, 4, 0, 0));
        c.setPreferredSize(new Dimension(180, Theme.FIELD_H));
        c.setMinimumSize(new Dimension(80, Theme.FIELD_H));
        c.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean sel, boolean f) {
                super.getListCellRendererComponent(l, v, i, sel, f);
                setBorder(new EmptyBorder(0, 10, 0, 10));
                setFont(Theme.plain(14));
                setForeground(Theme.TEXT);
                setOpaque(i >= 0);
                if (i >= 0) { setBackground(sel ? Theme.ROW_SELECTED : Color.WHITE); setPreferredSize(new Dimension(10, 36)); }
                return this;
            }
        });
        return c;
    }

    public static JScrollPane scroll(JComponent c) {
        JScrollPane sp = new JScrollPane(c, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED, ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        sp.setBorder(null);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.getVerticalScrollBar().setUnitIncrement(18);
        return sp;
    }
}
