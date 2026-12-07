package frontend.sales.screens;

import frontend.sales.model.Models.*;
import frontend.sales.service.SalesBackend;
import frontend.sales.ui.*;
import frontend.sales.ui.DataTable.Col;
import frontend.sales.ui.Widgets.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import javax.swing.*;

/** Screen 3 – Sales History with search, filters, statistics and pagination. */
public class SalesHistoryScreen extends BasePage {
    private static final Customer ALL = new Customer(null, "All Customers", "", "", "");
    private final RoundField search = new RoundField("Search by invoice number or customer...", Icons.Type.SEARCH);
    private final RoundField from = Ui.dateField(), to = Ui.dateField();
    private final JComboBox<Customer> customer = Ui.combo(new Customer[]{ALL});
    private final JComboBox<String> status = Ui.combo(new String[]{"All", "Paid", "Partial", "Unpaid"});
    private final StatCard cInvoices = new StatCard(Icons.Type.RECEIPT, Theme.INFO, "Total Invoices");
    private final StatCard cSales = new StatCard(Icons.Type.CART, Theme.ACCENT, "Total Sales");
    private final StatCard cPending = new StatCard(Icons.Type.CLOCK, Theme.WARNING, "Pending Amount");
    private final DataTable table = new DataTable(
            new String[]{"Invoice ID", "Customer Name", "Date", "Total Amount", "Paid Amount", "Remaining", "Status", "Actions"},
            new Col[]{Col.TEXT, Col.TEXT, Col.TEXT, Col.MONEY, Col.MONEY, Col.MONEY, Col.BADGE, Col.ACTION},
            "No invoices match your filters.");
    private boolean updating;

    public SalesHistoryScreen(SalesBackend be, Nav nav) {
        super(be, nav);
        VPanel top = new VPanel();
        top.addFull(Widgets.header("Sales History", "Browse and manage all sales invoices.")).gap(Theme.GAP);

        AppButton reset = Ui.secondary("Reset Filters", Icons.Type.REFRESH);
        Card filters = new Card(new BorderLayout(), 16);
        filters.add(Ui.gridRow(12, new double[]{2.2, 1, 1, 1.4, 1, 0},
                Ui.labeled("Search", search), Ui.labeled("Date From", from), Ui.labeled("Date To", to),
                Ui.labeled("Customer", customer), Ui.labeled("Payment Status", status), reset));
        top.addFull(filters).gap(Theme.GAP);

        JPanel stats = new JPanel(new GridLayout(1, 3, Theme.GAP, 0));
        stats.setOpaque(false);
        stats.add(cInvoices); stats.add(cSales); stats.add(cPending);
        top.addFull(stats).gap(Theme.GAP);
        body.add(top, BorderLayout.NORTH);

        table.setPageSize(10);
        table.setColumnWidths(110, 170, 110, 120, 120, 120, 100, 90);
        table.onClick(true, (key, c) -> nav.go(Pages.DETAILS, key));
        for (int i = 0; i < table.getTable().getColumnCount(); i++) { /* keep default widths */ }
        body.add(table, BorderLayout.CENTER);

        Runnable apply = this::reloadSales;
        Ui.onChangeDebounced(search, 300, () -> { if (!updating) apply.run(); });
        Ui.onChangeDebounced(from, 400, () -> { if (!updating) apply.run(); });
        Ui.onChangeDebounced(to, 400, () -> { if (!updating) apply.run(); });
        customer.addActionListener(e -> { if (!updating) apply.run(); });
        status.addActionListener(e -> { if (!updating) apply.run(); });
        reset.addActionListener(e -> {
            updating = true;
            search.setText(""); from.setText(""); to.setText(""); customer.setSelectedIndex(0); status.setSelectedIndex(0);
            from.setInvalid(false); to.setInvalid(false);
            updating = false;
            reloadSales();
        });
    }

    @Override public void focusSearch() { search.requestFocusInWindow(); }

    @Override public void onShow(Object arg) {
        if (arg instanceof String) { updating = true; search.setText((String) arg); updating = false; }
        load(() -> be.searchCustomers(""), list -> {
            updating = true;
            Customer sel = (Customer) customer.getSelectedItem();
            DefaultComboBoxModel<Customer> m = new DefaultComboBoxModel<>();
            m.addElement(ALL);
            Customer keep = ALL;
            for (Customer c : list) { m.addElement(c); if (sel != null && c.id != null && c.id.equals(sel.id)) keep = c; }
            customer.setModel(m);
            customer.setSelectedItem(keep);
            updating = false;
            reloadSales();
        });
    }

    private void reloadSales() {
        SaleFilter f = new SaleFilter();
        f.query = search.getText();
        f.from = Ui.parseDate(from);
        f.to = Ui.parseDate(to);
        Customer c = (Customer) customer.getSelectedItem();
        f.customerId = c == null ? null : c.id;
        f.status = "All".equals(status.getSelectedItem()) ? null : (String) status.getSelectedItem();
        load(() -> be.listSales(f), sales -> {
            List<Object[]> rows = new ArrayList<>();
            List<String> keys = new ArrayList<>();
            double total = 0, pending = 0;
            for (Sale s : sales) {
                rows.add(new Object[]{s.id, s.customerName, Theme.DATE.format(s.date), Theme.money(s.total()), Theme.money(s.paid()),
                        Theme.money(s.remaining()), s.status(), "View Details"});
                keys.add(s.id);
                total += s.total(); pending += s.remaining();
            }
            table.setRows(rows, keys);
            cInvoices.set(String.valueOf(sales.size()), "Matching invoices");
            cSales.set(Theme.money(total), "Invoiced amount");
            cPending.set(Theme.money(pending), "Not yet collected");
        });
    }
}
