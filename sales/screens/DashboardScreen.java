package frontend.sales.screens;

import frontend.sales.model.Models.*;
import frontend.sales.service.SalesBackend;
import frontend.sales.ui.*;
import frontend.sales.ui.DataTable.Col;
import frontend.sales.ui.Widgets.*;
import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.swing.*;

/** Screen 1 – Sales Dashboard. */
public class DashboardScreen extends BasePage {
    private final StatCard today = new StatCard(Icons.Type.CART, Theme.ACCENT, "Today's Sales");
    private final StatCard invoices = new StatCard(Icons.Type.RECEIPT, Theme.INFO, "Total Invoices");
    private final StatCard paid = new StatCard(Icons.Type.WALLET, Theme.SUCCESS, "Paid Amount");
    private final StatCard pending = new StatCard(Icons.Type.CLOCK, Theme.WARNING, "Pending Payments");
    private final DataTable recent = new DataTable(new String[]{"Invoice ID", "Customer", "Date", "Total", "Status", "Action"},
            new Col[]{Col.TEXT, Col.TEXT, Col.TEXT, Col.MONEY, Col.BADGE, Col.ACTION}, "No invoices yet.");
    private final BarChart chart = new BarChart();
    private final JPanel activities = new JPanel(new GridLayout(0, 1, 0, 0));

    private static class Data { DashboardStats stats; List<Sale> sales; List<Activity> acts; }

    public DashboardScreen(SalesBackend be, Nav nav) {
        super(be, nav);
        AppButton refresh = Ui.secondary("Refresh", Icons.Type.REFRESH);
        refresh.addActionListener(e -> reload());
        body.add(Widgets.header("Sales Dashboard", "Monitor your sales performance and daily activity.", refresh), BorderLayout.NORTH);

        VPanel col = new VPanel();
        JPanel stats = new JPanel(new GridLayout(1, 4, Theme.GAP, 0));
        stats.setOpaque(false);
        stats.add(today); stats.add(invoices); stats.add(paid); stats.add(pending);
        col.addFull(stats).gap(Theme.PAD);

        recent.setAutoHeight(6);
        recent.setColumnWidths(90, 150, 100, 150, 90, 60);
        recent.onClick(true, (key, c) -> nav.go(Pages.DETAILS, key));
        AppButton viewAll = Ui.ghost("View All", null).small();
        viewAll.addActionListener(e -> nav.go(Pages.HISTORY, null));
        JPanel left = new JPanel(new BorderLayout(0, 12));
        left.setOpaque(false);
        JPanel lh = new JPanel(new BorderLayout());
        lh.setOpaque(false);
        lh.add(Widgets.sectionTitle("Recent Sales"), BorderLayout.WEST);
        lh.add(viewAll, BorderLayout.EAST);
        left.add(lh, BorderLayout.NORTH);
        left.add(recent, BorderLayout.CENTER);

        Card overview = new Card(new BorderLayout(0, 8), 18);
        overview.add(Widgets.sectionTitle("Sales Overview"), BorderLayout.NORTH);
        overview.add(chart, BorderLayout.CENTER);
        overview.add(Ui.label("Daily sales – last 7 days", Theme.plain(12), Theme.TEXT2), BorderLayout.SOUTH);

        JPanel mid = new JPanel(new GridBagLayout());
        mid.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.BOTH; g.weighty = 1; g.gridy = 0;
        g.gridx = 0; g.weightx = 0.62; mid.add(left, g);
        g.gridx = 1; g.weightx = 0.38; g.insets = new Insets(0, Theme.GAP, 0, 0); mid.add(overview, g);
        col.addFull(mid).gap(Theme.PAD);

        Card act = new Card(new BorderLayout(0, 10), 18);
        act.add(Widgets.sectionTitle("Recent Activities"), BorderLayout.NORTH);
        activities.setOpaque(false);
        act.add(activities, BorderLayout.CENTER);
        col.addFull(act);
        body.add(Ui.scroll(col), BorderLayout.CENTER);
    }

    @Override public void onShow(Object arg) { reload(); }

    private void reload() {
        load(() -> {
            Data d = new Data();
            d.stats = be.dashboard();
            d.sales = be.listSales(null);
            d.acts = be.recentActivities(6);
            return d;
        }, d -> {
            today.set(Theme.money(d.stats.todaySales), "Total invoiced today");
            invoices.set(String.valueOf(d.stats.invoicesToday), "Invoices created today");
            paid.set(Theme.money(d.stats.paidToday), "Collected today");
            pending.set(Theme.money(d.stats.pending), d.stats.unpaidInvoices + " invoices not fully paid");
            List<Object[]> rows = new ArrayList<>();
            List<String> keys = new ArrayList<>();
            for (Sale s : d.sales.subList(0, Math.min(6, d.sales.size()))) {
                rows.add(new Object[]{s.id, s.customerName, Theme.DATE.format(s.date), Theme.money(s.total()), s.status(), "View"});
                keys.add(s.id);
            }
            recent.setRows(rows, keys);
            chart.set(d.stats.labels, d.stats.daily);
            activities.removeAll();
            if (d.acts.isEmpty()) activities.add(Ui.label("No recent activity.", Theme.plain(13), Theme.TEXT2));
            DateTimeFormatter f = DateTimeFormatter.ofPattern("dd MMM, HH:mm", Locale.ENGLISH);
            for (Activity a : d.acts) activities.add(activityRow(a, f));
            activities.revalidate();
            activities.repaint();
        });
    }

    private JComponent activityRow(Activity a, DateTimeFormatter f) {
        Icons.Type t = "payment".equals(a.type) ? Icons.Type.WALLET : "return".equals(a.type) ? Icons.Type.RETURN : Icons.Type.CART;
        Color c = "payment".equals(a.type) ? Theme.SUCCESS : "return".equals(a.type) ? Theme.WARNING : Theme.ACCENT;
        JPanel r = new JPanel(new BorderLayout(12, 0));
        r.setOpaque(false);
        r.setBorder(BorderFactory.createEmptyBorder(8, 0, 8, 0));
        JLabel ic = new JLabel(Icons.of(t, 18, c));
        r.add(ic, BorderLayout.WEST);
        r.add(Ui.label(a.text, Theme.plain(13), Theme.TEXT), BorderLayout.CENTER);
        r.add(Ui.label(f.format(a.time), Theme.plain(12), Theme.TEXT2), BorderLayout.EAST);
        return r;
    }
}
