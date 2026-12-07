package frontend.sales.ui;

import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.geom.Ellipse2D;
import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;

/** Unified dialogs: messages, confirmations and form shells. Esc closes, Enter triggers the default button. */
public final class Dialogs {
    private Dialogs() {}

    public enum Kind { INFO, SUCCESS, WARNING, DANGER }

    private static Window owner(Component c) { return c == null ? null : SwingUtilities.getWindowAncestor(c); }

    private static String html(String s, int width) {
        String e = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\n", "<br>");
        return "<html><body style='width:" + width + "px'>" + e + "</body></html>";
    }

    private static void closeOnEsc(JDialog d, Runnable r) {
        d.getRootPane().registerKeyboardAction((ActionEvent e) -> r.run(),
                KeyStroke.getKeyStroke("ESCAPE"), JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    /** Shows a modal dialog; returns the index of the clicked button, or -1 if dismissed (Esc). The last button is the primary one. */
    public static int choice(Component parent, Kind kind, String title, String message, JComponent details, String... buttons) {
        JDialog d = new JDialog(owner(parent), Dialog.ModalityType.APPLICATION_MODAL);
        d.setUndecorated(true);
        int[] result = {-1};
        Color kc = kind == Kind.SUCCESS ? Theme.SUCCESS : kind == Kind.DANGER ? Theme.DANGER : kind == Kind.WARNING ? Theme.WARNING : Theme.INFO;
        Icons.Type it = kind == Kind.SUCCESS ? Icons.Type.CHECK : Icons.Type.ALERT;

        JPanel root = new JPanel(new BorderLayout(0, 18));
        root.setBackground(Color.WHITE);
        root.setBorder(new CompoundBorder(new LineBorder(Theme.BORDER), new EmptyBorder(24, 24, 20, 24)));

        JComponent ic = new JComponent() {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(Theme.alpha(kc, 32));
                g.fill(new Ellipse2D.Double(0, 0, 44, 44));
                Icons.paint(g, it, 10, 10, 24, kc);
                g.dispose();
            }
        };
        ic.setPreferredSize(new Dimension(44, 44));
        JPanel top = new JPanel(new BorderLayout(16, 0));
        top.setOpaque(false);
        JPanel icWrap = new JPanel(new BorderLayout());
        icWrap.setOpaque(false);
        icWrap.add(ic, BorderLayout.NORTH);
        top.add(icWrap, BorderLayout.WEST);
        JPanel text = new JPanel(new BorderLayout(0, 6));
        text.setOpaque(false);
        text.add(Ui.label(title, Theme.bold(18), Theme.TEXT), BorderLayout.NORTH);
        JLabel msg = Ui.label(html(message, 340), Theme.plain(14), Theme.TEXT2);
        text.add(msg, BorderLayout.CENTER);
        top.add(text, BorderLayout.CENTER);
        root.add(top, BorderLayout.NORTH);
        if (details != null) root.add(details, BorderLayout.CENTER);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btns.setOpaque(false);
        AppButton def = null;
        for (int i = 0; i < buttons.length; i++) {
            boolean last = i == buttons.length - 1;
            AppButton b = last ? (kind == Kind.DANGER ? Ui.danger(buttons[i], null) : Ui.primary(buttons[i], null)) : Ui.secondary(buttons[i], null);
            final int idx = i;
            b.addActionListener(e -> { result[0] = idx; d.dispose(); });
            btns.add(b);
            if (last) def = b;
        }
        root.add(btns, BorderLayout.SOUTH);
        d.setContentPane(root);
        d.getRootPane().setDefaultButton(def);
        closeOnEsc(d, d::dispose);
        d.pack();
        d.setLocationRelativeTo(owner(parent));
        d.setVisible(true);
        return result[0];
    }

    public static boolean confirm(Component parent, String title, String message, JComponent details, String okText, Kind kind) {
        return choice(parent, kind, title, message, details, "Cancel", okText) == 1;
    }

    public static void info(Component parent, String title, String message) { choice(parent, Kind.INFO, title, message, null, "OK"); }
    public static void success(Component parent, String title, String message) { choice(parent, Kind.SUCCESS, title, message, null, "OK"); }
    public static void warning(Component parent, String title, String message) { choice(parent, Kind.WARNING, title, message, null, "OK"); }
    public static void error(Component parent, String title, String message) { choice(parent, Kind.DANGER, title, message, null, "OK"); }

    /** Summary table shown inside confirmation dialogs: label/value rows. */
    public static JComponent summary(String... kv) {
        JPanel p = new JPanel(new GridLayout(0, 2, 12, 8));
        p.setBackground(Theme.BG);
        p.setBorder(new EmptyBorder(14, 16, 14, 16));
        for (int i = 0; i + 1 < kv.length; i += 2) {
            p.add(Ui.label(kv[i], Theme.plain(13), Theme.TEXT2));
            JLabel v = Ui.label(kv[i + 1], Theme.bold(13), Theme.TEXT);
            v.setHorizontalAlignment(SwingConstants.RIGHT);
            p.add(v);
        }
        return p;
    }

    /** Shell for form dialogs (title + close button + padded body). Caller adds its own buttons to the body. */
    public static JDialog form(Component parent, String title, JComponent body, int width) {
        JDialog d = new JDialog(owner(parent), Dialog.ModalityType.APPLICATION_MODAL);
        d.setUndecorated(true);
        JPanel root = new JPanel(new BorderLayout(0, 16));
        root.setBackground(Color.WHITE);
        root.setBorder(new CompoundBorder(new LineBorder(Theme.BORDER), new EmptyBorder(22, 24, 20, 24)));
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(Ui.label(title, Theme.bold(18), Theme.TEXT), BorderLayout.WEST);
        root.add(head, BorderLayout.NORTH);
        root.add(body, BorderLayout.CENTER);
        root.setPreferredSize(new Dimension(width, root.getPreferredSize().height));
        d.setContentPane(root);
        closeOnEsc(d, d::dispose);
        d.pack();
        d.setLocationRelativeTo(owner(parent));
        return d;
    }
}
