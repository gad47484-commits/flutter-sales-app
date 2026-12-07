package frontend.sales;

import frontend.sales.model.Models.DashboardStats;
import frontend.sales.screens.*;
import frontend.sales.service.SalesBackend;
import frontend.sales.ui.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.geom.Ellipse2D;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;

/** Sales module shell: sidebar + top bar + CardLayout content. Embeddable in any window; all navigation happens inside it. */
public class SalesShell extends JPanel implements Nav {
    private final SalesBackend be;
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final Map<String, Page> pages = new LinkedHashMap<>();
    private final Map<String, SidebarItem> items = new LinkedHashMap<>();
    private final Map<String, String[]> titles = new LinkedHashMap<>();
    private final JLabel title = Ui.label("", Theme.bold(20), Theme.TEXT);
    private final JLabel crumb = Ui.label("", Theme.plain(12), Theme.TEXT2);
    private final RoundField quick = new RoundField("Quick search invoices...", Icons.Type.SEARCH);
    private final Runnable onLogout;
    private String current;

    public SalesShell(SalesBackend be, String userName, Runnable onLogout) {
        super(new BorderLayout());
        this.be = be;
        this.onLogout = onLogout != null ? onLogout : () -> {
            Window w = SwingUtilities.getWindowAncestor(this);
            if (w != null) w.dispose();
        };
        setBackground(Theme.BG);

        register(Pages.DASHBOARD, "Dashboard", Pages.DASHBOARD, new DashboardScreen(be, this));
        register(Pages.POS, "New Sale / POS", Pages.POS, new NewSaleScreen(be, this));
        register(Pages.HISTORY, "Sales History", Pages.HISTORY, new SalesHistoryScreen(be, this));
        register(Pages.DETAILS, "Sale Details", Pages.HISTORY, new SaleDetailsScreen(be, this));
        register(Pages.CUSTOMERS, "Customers", Pages.CUSTOMERS, new CustomersScreen(be, this));
        register(Pages.CUSTOMER_DETAILS, "Customer Details", Pages.CUSTOMERS, new CustomerDetailsScreen(be, this));
        register(Pages.PAYMENTS, "Payments", Pages.PAYMENTS, new PaymentsScreen(be, this));
        register(Pages.RETURNS, "Sales Returns", Pages.RETURNS, new SalesReturnsScreen(be, this));
        register(Pages.RETURN_DETAILS, "Return Details", Pages.RETURNS, new ReturnDetailsScreen(be, this));

        add(buildSidebar(userName), BorderLayout.WEST);
        JPanel right = new JPanel(new BorderLayout());
        right.setOpaque(false);
        right.add(buildTopBar(userName), BorderLayout.NORTH);
        content.setOpaque(false);
        right.add(content, BorderLayout.CENTER);
        add(right, BorderLayout.CENTER);
        installShortcuts();
        go(Pages.DASHBOARD, null);
    }

    private void register(String key, String label, String parent, Page page) {
        pages.put(key, page);
        titles.put(key, new String[]{label, parent});
        content.add((Component) page, key);
    }

    // ---------- navigation ----------

    @Override public void go(String page, Object arg) {
        if (!SwingUtilities.isEventDispatchThread()) { SwingUtilities.invokeLater(() -> go(page, arg)); return; }
        Page p = pages.get(page);
        if (p == null) return;
        current = page;
        String[] t = titles.get(page);
        title.setText(t[0]);
        String parent = t[1];
        crumb.setText("Sales Module  ›  " + titles.get(parent)[0] + (parent.equals(page) ? "" : "  ›  " + t[0]));
        for (Map.Entry<String, SidebarItem> e : items.entrySet()) e.getValue().setActive(e.getKey().equals(parent));
        cards.show(content, page);
        p.onShow(arg);
    }

    private void installShortcuts() {
        JComponent rp = this;
        bind(rp, "ctrl N", "newSale", () -> go(Pages.POS, null));
        bind(rp, "ctrl F", "search", () -> { if (current != null) pages.get(current).focusSearch(); });
        bind(rp, "ctrl S", "save", () -> { if (current != null) pages.get(current).save(); });
    }

    private static void bind(JComponent rp, String keys, String name, Runnable r) {
        rp.getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(keys), name);
        rp.getActionMap().put(name, new AbstractAction() { public void actionPerformed(ActionEvent e) { r.run(); } });
    }

    // ---------- sidebar ----------

    private JComponent buildSidebar(String userName) {
        JPanel side = new JPanel(new BorderLayout());
        side.setBackground(Theme.PRIMARY_DARK);
        side.setPreferredSize(new Dimension(Theme.SIDEBAR_W, 100));

        JPanel brand = new JPanel(new BorderLayout(12, 0));
        brand.setOpaque(false);
        brand.setBorder(new EmptyBorder(22, 20, 18, 16));
        JComponent logo = new JComponent() {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(Theme.ACCENT);
                g.fillRoundRect(0, 0, 40, 40, 12, 12);
                Icons.paint(g, Icons.Type.CART, 9, 9, 22, Color.WHITE);
                g.dispose();
            }
        };
        logo.setPreferredSize(new Dimension(40, 40));
        JPanel lw = new JPanel(new BorderLayout());
        lw.setOpaque(false);
        lw.add(logo, BorderLayout.NORTH);
        brand.add(lw, BorderLayout.WEST);
        JPanel bt = new JPanel(new GridLayout(2, 1, 0, 2));
        bt.setOpaque(false);
        bt.add(Ui.label("<html>SALES MANAGEMENT<br>SYSTEM</html>", Theme.bold(12), Color.WHITE));
        JPanel brandText = new JPanel(new BorderLayout());
        brandText.setOpaque(false);
        brandText.add(Ui.label("<html><div style='line-height:1.25'>SALES MANAGEMENT<br>SYSTEM</div></html>", Theme.bold(12), Color.WHITE), BorderLayout.CENTER);
        brand.add(brandText, BorderLayout.CENTER);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(brand, BorderLayout.NORTH);
        JLabel module = Ui.label("SALES MODULE", Theme.bold(11), new Color(0x4FD6C4));
        module.setBorder(new EmptyBorder(4, 26, 10, 0));
        top.add(module, BorderLayout.SOUTH);

        JPanel menu = new JPanel();
        menu.setOpaque(false);
        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        addItem(menu, Pages.DASHBOARD, "Dashboard", Icons.Type.DASHBOARD);
        addItem(menu, Pages.POS, "New Sale / POS", Icons.Type.CART);
        addItem(menu, Pages.HISTORY, "Sales History", Icons.Type.RECEIPT);
        addItem(menu, Pages.CUSTOMERS, "Customers", Icons.Type.USERS);
        addItem(menu, Pages.PAYMENTS, "Payments", Icons.Type.WALLET);
        addItem(menu, Pages.RETURNS, "Sales Returns", Icons.Type.RETURN);

        JPanel upper = new JPanel(new BorderLayout());
        upper.setOpaque(false);
        upper.add(top, BorderLayout.NORTH);
        upper.add(menu, BorderLayout.CENTER);
        side.add(upper, BorderLayout.NORTH);

        JPanel bottom = new JPanel(new BorderLayout(0, 8));
        bottom.setOpaque(false);
        bottom.setBorder(new CompoundBorderTop());
        JPanel user = new JPanel(new BorderLayout(10, 0));
        user.setOpaque(false);
        user.setBorder(new EmptyBorder(0, 20, 0, 12));
        user.add(avatar(userName, 36, Theme.PRIMARY), BorderLayout.WEST);
        JPanel ut = new JPanel(new GridLayout(2, 1));
        ut.setOpaque(false);
        ut.add(Ui.label(userName, Theme.bold(13), Color.WHITE));
        ut.add(Ui.label("Sales Employee", Theme.plain(11), new Color(0xA9C2C9)));
        user.add(ut, BorderLayout.CENTER);
        bottom.add(user, BorderLayout.NORTH);
        SidebarItem logout = new SidebarItem("Logout", Icons.Type.LOGOUT);
        logout.addActionListener(e -> {
            if (Dialogs.confirm(this, "Log out", "Do you want to leave the Sales module?", null, "Log out", Dialogs.Kind.WARNING)) onLogout.run();
        });
        bottom.add(logout, BorderLayout.SOUTH);
        side.add(bottom, BorderLayout.SOUTH);
        return side;
    }

    /** Thin separator + spacing above the user block. */
    private static class CompoundBorderTop extends javax.swing.border.AbstractBorder {
        @Override public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
            g.setColor(new Color(255, 255, 255, 28));
            g.drawLine(x + 16, y + 8, x + w - 16, y + 8);
        }
        @Override public Insets getBorderInsets(Component c) { return new Insets(22, 0, 12, 0); }
    }

    private void addItem(JPanel menu, String key, String label, Icons.Type icon) {
        SidebarItem it = new SidebarItem(label, icon);
        it.addActionListener(e -> go(key, null));
        items.put(key, it);
        menu.add(it);
    }

    private static JComponent avatar(String name, int size, Color bg) {
        String initial = name == null || name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase();
        JComponent c = new JComponent() {
            @Override protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g.setColor(bg);
                g.fill(new Ellipse2D.Double(0, 0, size, size));
                g.setColor(Color.WHITE);
                g.setFont(Theme.bold(size * 0.42f));
                FontMetrics fm = g.getFontMetrics();
                g.drawString(initial, (size - fm.stringWidth(initial)) / 2, (size - fm.getHeight()) / 2 + fm.getAscent());
                g.dispose();
            }
        };
        c.setPreferredSize(new Dimension(size, size));
        return c;
    }

    // ---------- top bar ----------

    private JComponent buildTopBar(String userName) {
        JPanel bar = new JPanel(new BorderLayout(16, 0));
        bar.setBackground(Color.WHITE);
        bar.setPreferredSize(new Dimension(100, Theme.TOPBAR_H));
        bar.setBorder(new javax.swing.border.CompoundBorder(new MatteBorder(0, 0, 1, 0, Theme.BORDER), new EmptyBorder(0, Theme.PAD, 0, Theme.PAD)));

        JPanel left = new JPanel(new GridLayout(2, 1, 0, 0));
        left.setOpaque(false);
        left.setBorder(new EmptyBorder(14, 0, 12, 0));
        left.add(title);
        left.add(crumb);
        bar.add(left, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 13));
        right.setOpaque(false);
        if (be.isDemo()) {
            JLabel demo = Ui.label("DEMO DATA – backend not connected", Theme.bold(11), new Color(0x9A6A12));
            demo.setOpaque(true);
            demo.setBackground(new Color(0xFFF3D6));
            demo.setBorder(new EmptyBorder(6, 12, 6, 12));
            demo.setToolTipText("Sample in-memory data is shown until the real Sales Back-End adapter is connected (see service/Backends.java).");
            right.add(demo);
        }
        quick.setPreferredSize(new Dimension(250, 40));
        quick.addActionListener(e -> {
            String q = quick.getText().trim();
            quick.setText("");
            go(Pages.HISTORY, q);
        });
        right.add(quick);
        AppButton bell = new AppButton("", Icons.Type.BELL, AppButton.Kind.SECONDARY);
        bell.setToolTipText("Notifications");
        bell.setPreferredSize(new Dimension(40, 40));
        bell.addActionListener(e -> notifications());
        right.add(bell);
        JLabel date = Ui.label(DateTimeFormatter.ofPattern("EEE, dd MMM yyyy", Locale.ENGLISH).format(LocalDate.now()), Theme.plain(13), Theme.TEXT2);
        date.setBorder(new EmptyBorder(11, 4, 0, 4));
        right.add(date);
        JComponent av = avatar(userName, 40, Theme.PRIMARY);
        right.add(av);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    private void notifications() {
        Async.run(be::dashboard, (DashboardStats d) -> {
            if (d.unpaidInvoices == 0) Dialogs.info(this, "Notifications", "You're all caught up. No invoices are waiting for payment.");
            else if (Dialogs.confirm(this, "Pending payments", d.unpaidInvoices + " invoice(s) are not fully paid.\nOutstanding amount: " + Theme.money(d.pending) + ".", null, "Open Payments", Dialogs.Kind.WARNING))
                go(Pages.PAYMENTS, null);
        }, e -> Dialogs.error(this, "Could not load notifications", Async.message(e)));
    }
}
