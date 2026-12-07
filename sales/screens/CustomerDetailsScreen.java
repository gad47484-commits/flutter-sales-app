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

/** Screen 6 – Customer Details. */
public class CustomerDetailsScreen extends BasePage {
    private final InfoCard info = new InfoCard("Customer Information", 4);
    private final StatCard purchases = new StatCard(Icons.Type.CART, Theme.ACCENT, "Total Purchases");
    private final StatCard paid = new StatCard(Icons.Type.WALLET, Theme.SUCCESS, "Total Paid");
    private final StatCard owing = new StatCard(Icons.Type.CLOCK, Theme.WARNING, "Outstanding Balance");
    private final StatCard count = new StatCard(Icons.Type.RECEIPT, Theme.INFO, "Number of Invoices");
    private final DataTable history = new DataTable(new String[]{"Invoice ID", "Date", "Total", "Paid", "Remaining", "Status", "View"},
            new Col[]{Col.TEXT, Col.TEXT, Col.MONEY, Col.MONEY, Col.MONEY, Col.BADGE, Col.ACTION}, "This customer has no invoices yet.");
    private final DataTable account = new DataTable(new String[]{"Date", "Invoice", "Payment Method", "Amount", "Reference"},
            new Col[]{Col.TEXT, Col.TEXT, Col.TEXT, Col.MONEY, Col.TEXT}, "No payments recorded for this customer.");
    private Customer customer;

    public CustomerDetailsScreen(SalesBackend be, Nav nav) {
        super(be, nav);
        AppButton back = Ui.secondary("Back to Customers", Icons.Type.BACK);
        back.addActionListener(e -> nav.go(Pages.CUSTOMERS, null));
        body.add(Widgets.header("Customer Details", "Account, purchases and balance of the customer.", back), BorderLayout.NORTH);

        VPanel col = new VPanel();
        col.addFull(info).gap(Theme.GAP);
        JPanel stats = new JPanel(new GridLayout(1, 4, Theme.GAP, 0));
        stats.setOpaque(false);
        stats.add(purchases); stats.add(paid); stats.add(owing); stats.add(count);
        col.addFull(stats).gap(Theme.PAD);

        col.addFull(Widgets.sectionTitle("Purchase History")).gap(10);
        history.setAutoHeight(8);
        history.onClick(true, (key, c) -> nav.go(Pages.DETAILS, key));
        col.addFull(history).gap(Theme.PAD);
        col.addFull(Widgets.sectionTitle("Account Information – Payments")).gap(10);
        account.setAutoHeight(6);
        col.addFull(account).gap(Theme.PAD);

        AppButton view = Ui.secondary("View Invoice", Icons.Type.EYE);
        AppButton pay = Ui.primary("Record Payment", Icons.Type.WALLET);
        AppButton edit = Ui.secondary("Edit Customer", Icons.Type.EDIT);
        edit.setVisible(be.supportsCustomerEdit());
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        actions.setOpaque(false);
        actions.add(view); actions.add(pay); actions.add(edit);
        col.addFull(actions);
        body.add(Ui.scroll(col), BorderLayout.CENTER);

        view.addActionListener(e -> {
            Object key = history.getSelectedKey();
            if (key == null) Dialogs.info(this, "Select an invoice", "Click an invoice in the Purchase History table first, then press View Invoice.");
            else nav.go(Pages.DETAILS, key);
        });
        pay.addActionListener(e -> { if (customer != null) nav.go(Pages.PAYMENTS, customer); });
        edit.addActionListener(e -> {
            if (customer != null) CustomerDialog.show(this, be, customer, c -> onShow(c.id));
        });
    }

    @Override public void onShow(Object arg) {
        if (!(arg instanceof String)) return;
        String id = (String) arg;
        load(() -> new Object[]{be.getCustomer(id), be.customerSales(id)}, r -> {
            customer = (Customer) r[0];
            @SuppressWarnings("unchecked") List<Sale> sales = (List<Sale>) r[1];
            info.set("Customer Name", customer.name, "Phone", customer.phone, "Address", customer.address, "Notes", customer.notes);
            purchases.set(Theme.money(customer.totalPurchases), "Across all invoices");
            paid.set(Theme.money(customer.totalPaid), "Collected so far");
            owing.set(Theme.money(customer.outstanding), customer.outstanding > 0.005 ? "Still to be collected" : "Account is settled");
            count.set(String.valueOf(customer.invoices), "Invoices issued");
            List<Object[]> rows = new ArrayList<>();
            List<String> keys = new ArrayList<>();
            List<Object[]> prow = new ArrayList<>();
            List<Integer> pkeys = new ArrayList<>();
            for (Sale s : sales) {
                rows.add(new Object[]{s.id, Theme.DATE.format(s.date), Theme.money(s.total()), Theme.money(s.paid()), Theme.money(s.remaining()), s.status(), "View"});
                keys.add(s.id);
                for (Payment p : s.payments) { prow.add(new Object[]{Theme.DATE.format(p.date), s.id, p.method, Theme.money(p.amount), p.reference}); pkeys.add(pkeys.size()); }
            }
            history.setRows(rows, keys);
            account.setRows(prow, pkeys);
        });
    }
}
