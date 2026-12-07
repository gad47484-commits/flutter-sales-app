package frontend.sales.screens;

import frontend.sales.model.Models.*;
import frontend.sales.service.SalesBackend;
import frontend.sales.ui.*;
import frontend.sales.ui.DataTable.Col;
import frontend.sales.ui.Widgets.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.*;

/** Screen 7 – Payments Management. */
public class PaymentsScreen extends BasePage {
    private final RoundField invoice = new RoundField("Invoice number...", Icons.Type.SEARCH);
    private final RoundField customer = new RoundField("Customer name...", Icons.Type.SEARCH);
    private final RoundField from = Ui.dateField(), to = Ui.dateField();
    private final JComboBox<String> status = Ui.combo(new String[]{"All", "Paid", "Partial", "Unpaid"});
    private final StatCard collected = new StatCard(Icons.Type.WALLET, Theme.SUCCESS, "Total Collected");
    private final StatCard pending = new StatCard(Icons.Type.CLOCK, Theme.WARNING, "Pending Payments");
    private final StatCard partial = new StatCard(Icons.Type.RECEIPT, Theme.INFO, "Partial Payments");
    private final DataTable table = new DataTable(
            new String[]{"Invoice ID", "Customer", "Invoice Total", "Paid Amount", "Remaining Amount", "Last Payment", "Status", "Action"},
            new Col[]{Col.TEXT, Col.TEXT, Col.MONEY, Col.MONEY, Col.MONEY, Col.TEXT, Col.BADGE, Col.ACTION}, "No invoices match your filters.");
    private final Map<String, Boolean> payable = new HashMap<>();
    private boolean updating;
    private String openInvoice;

    public PaymentsScreen(SalesBackend be, Nav nav) {
        super(be, nav);
        VPanel top = new VPanel();
        top.addFull(Widgets.header("Payments Management", "Track and manage customer payments.")).gap(Theme.GAP);
        JPanel stats = new JPanel(new GridLayout(1, 3, Theme.GAP, 0));
        stats.setOpaque(false);
        stats.add(collected); stats.add(pending); stats.add(partial);
        top.addFull(stats).gap(Theme.GAP);
        AppButton reset = Ui.secondary("Reset", Icons.Type.REFRESH);
        Card filters = new Card(new BorderLayout(), 16);
        filters.add(Ui.gridRow(12, new double[]{1.3, 1.3, 1, 1, 1, 0},
                Ui.labeled("Search Invoice", invoice), Ui.labeled("Search Customer", customer), Ui.labeled("Date From", from),
                Ui.labeled("Date To", to), Ui.labeled("Payment Status", status), reset));
        top.addFull(filters).gap(Theme.GAP);
        body.add(top, BorderLayout.NORTH);

        table.setPageSize(10);
        table.setColumnWidths(100, 160, 120, 120, 130, 110, 90, 130);
        table.onClick(false, (key, c) -> {
            String id = (String) key;
            if (Boolean.TRUE.equals(payable.get(id))) openPayment(id); else nav.go(Pages.DETAILS, id);
        });
        body.add(table, BorderLayout.CENTER);

        Runnable apply = this::reload;
        for (RoundField f : new RoundField[]{invoice, customer, from, to}) Ui.onChangeDebounced(f, 350, () -> { if (!updating) apply.run(); });
        status.addActionListener(e -> { if (!updating) apply.run(); });
        reset.addActionListener(e -> { clearFilters(); reload(); });
    }

    private void clearFilters() {
        updating = true;
        invoice.setText(""); customer.setText(""); from.setText(""); to.setText(""); status.setSelectedIndex(0);
        from.setInvalid(false); to.setInvalid(false);
        updating = false;
    }

    @Override public void focusSearch() { invoice.requestFocusInWindow(); }

    @Override public void onShow(Object arg) {
        openInvoice = null;
        if (arg instanceof String) { clearFilters(); openInvoice = (String) arg; }
        else if (arg instanceof Customer) { clearFilters(); updating = true; customer.setText(((Customer) arg).name); updating = false; }
        reload();
    }

    private void openPayment(String id) {
        load(() -> be.getSale(id), s -> PaymentDialog.show(this, be, s, this::reload));
    }

    private void reload() {
        SaleFilter f = new SaleFilter();
        f.invoiceQuery = invoice.getText();
        f.customerQuery = customer.getText();
        f.from = Ui.parseDate(from);
        f.to = Ui.parseDate(to);
        f.status = "All".equals(status.getSelectedItem()) ? null : (String) status.getSelectedItem();
        load(() -> be.listSales(f), sales -> {
            List<Object[]> rows = new ArrayList<>();
            List<String> keys = new ArrayList<>();
            payable.clear();
            double paid = 0, rem = 0, partialRem = 0;
            int partialCount = 0;
            for (Sale s : sales) {
                boolean can = s.remaining() > 0.005;
                payable.put(s.id, can);
                rows.add(new Object[]{s.id, s.customerName, Theme.money(s.total()), Theme.money(s.paid()), Theme.money(s.remaining()),
                        s.lastPayment() == null ? "—" : Theme.DATE.format(s.lastPayment()), s.status(), can ? "Record Payment" : "View"});
                keys.add(s.id);
                paid += s.paid(); rem += s.remaining();
                if ("Partial".equals(s.status())) { partialCount++; partialRem += s.remaining(); }
            }
            table.setRows(rows, keys);
            collected.set(Theme.money(paid), "Received on listed invoices");
            pending.set(Theme.money(rem), "Still to be collected");
            partial.set(String.valueOf(partialCount), Theme.money(partialRem) + " remaining");
            if (openInvoice != null) { String id = openInvoice; openInvoice = null; openPayment(id); }
        });
    }
}
