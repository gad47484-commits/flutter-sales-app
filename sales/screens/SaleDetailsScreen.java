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

/** Screen 4 – Sale Details. */
public class SaleDetailsScreen extends BasePage {
    private final InfoCard info = new InfoCard("Invoice", 5);
    private final DataTable items = new DataTable(new String[]{"Product Name", "Product Code", "Quantity", "Unit", "Unit Price", "Total"},
            new Col[]{Col.TEXT, Col.TEXT, Col.NUM, Col.TEXT, Col.MONEY, Col.MONEY}, "This invoice has no items.");
    private final DataTable payments = new DataTable(new String[]{"Payment Date", "Payment Method", "Amount", "Reference", "Notes"},
            new Col[]{Col.TEXT, Col.TEXT, Col.MONEY, Col.TEXT, Col.TEXT}, "No payments recorded yet.");
    private final KeyValueCard summary = new KeyValueCard("Payment Summary");
    private final AppButton pay = Ui.primary("Record Payment", Icons.Type.WALLET);
    private final AppButton ret = Ui.secondary("Create Return", Icons.Type.RETURN);
    private final AppButton print = Ui.secondary("Print Invoice", Icons.Type.PRINT);
    private Sale sale;

    public SaleDetailsScreen(SalesBackend be, Nav nav) {
        super(be, nav);
        AppButton back = Ui.secondary("Back to Sales History", Icons.Type.BACK);
        back.addActionListener(e -> nav.go(Pages.HISTORY, null));
        body.add(Widgets.header("Sale Details", "Full invoice information, items and payments.", back, print), BorderLayout.NORTH);

        VPanel col = new VPanel();
        col.addFull(info).gap(Theme.PAD);
        col.addFull(Widgets.sectionTitle("Products")).gap(10);
        items.setAutoHeight(8);
        col.addFull(items).gap(Theme.PAD);

        JPanel two = new JPanel(new GridBagLayout());
        two.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.BOTH; g.weighty = 1; g.anchor = GridBagConstraints.NORTH;
        g.gridx = 0; g.weightx = 0.34; two.add(summary, g);
        JPanel hist = new JPanel(new BorderLayout(0, 10));
        hist.setOpaque(false);
        hist.add(Widgets.sectionTitle("Payment History"), BorderLayout.NORTH);
        payments.setAutoHeight(5);
        hist.add(payments, BorderLayout.CENTER);
        g.gridx = 1; g.weightx = 0.66; g.insets = new Insets(0, Theme.GAP, 0, 0); two.add(hist, g);
        col.addFull(two).gap(Theme.PAD);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        actions.setOpaque(false);
        actions.add(pay);
        actions.add(ret);
        col.addFull(actions);
        body.add(Ui.scroll(col), BorderLayout.CENTER);

        pay.addActionListener(e -> { if (sale != null) nav.go(Pages.PAYMENTS, sale.id); });
        ret.addActionListener(e -> { if (sale != null) nav.go(Pages.RETURNS, sale.id); });
        print.addActionListener(e -> { if (sale != null) Printing.print(this, "Invoice " + sale.id, ReceiptText.invoice(sale)); });
    }

    @Override public void onShow(Object arg) {
        if (!(arg instanceof String)) return;
        String id = (String) arg;
        load(() -> be.getSale(id), s -> {
            sale = s;
            info.set("Invoice Number", s.id, "Invoice Date", Theme.DATE.format(s.date), "Customer Name", s.customerName,
                    "Customer Phone", s.customerPhone, "Invoice Status", s.status());
            List<Object[]> rows = new ArrayList<>();
            List<Integer> k = new ArrayList<>();
            for (SaleLine l : s.lines) {
                rows.add(new Object[]{l.name, l.code, l.qty, l.unit, Theme.money(l.unitPrice), Theme.money(l.total())});
                k.add(k.size());
            }
            items.setRows(rows, k);
            List<Object[]> pr = new ArrayList<>();
            List<Integer> pk = new ArrayList<>();
            for (Payment p : s.payments) {
                pr.add(new Object[]{Theme.DATE.format(p.date), p.method, Theme.money(p.amount), p.reference, p.notes});
                pk.add(pk.size());
            }
            payments.setRows(pr, pk);
            summary.reset();
            summary.add("Subtotal", Theme.money(s.total()), null, false);
            summary.add("Total Amount", Theme.money(s.total()), null, true);
            summary.add("Paid Amount", Theme.money(s.paid()), Theme.SUCCESS, false);
            summary.add("Remaining Amount", Theme.money(s.remaining()), s.remaining() > 0 ? Theme.DANGER : Theme.TEXT, false);
            summary.add("Payment Status", s.status(), Theme.statusColor(s.status()), false);
            summary.done();
            pay.setEnabled(s.remaining() > 0.005);
        });
    }
}
