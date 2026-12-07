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

/** Screen 5 – Customers List. */
public class CustomersScreen extends BasePage {
    private final RoundField search = new RoundField("Search customers by name or phone...", Icons.Type.SEARCH);
    private final StatCard total = new StatCard(Icons.Type.USERS, Theme.INFO, "Total Customers");
    private final StatCard owing = new StatCard(Icons.Type.WALLET, Theme.WARNING, "Customers with Outstanding Balance");
    private final DataTable table = new DataTable(new String[]{"Customer Name", "Phone", "Address", "Total Purchases", "Outstanding Balance", "Actions"},
            new Col[]{Col.TEXT, Col.TEXT, Col.TEXT, Col.MONEY, Col.MONEY, Col.ACTION}, "No customers found.");

    public CustomersScreen(SalesBackend be, Nav nav) {
        super(be, nav);
        AppButton add = Ui.primary("Add New Customer", Icons.Type.PLUS);
        add.addActionListener(e -> CustomerDialog.show(this, be, null, c -> reload()));
        VPanel top = new VPanel();
        top.addFull(Widgets.header("Customers", "Manage your customers and their accounts.", add)).gap(Theme.GAP);
        JPanel stats = new JPanel(new GridLayout(1, 2, Theme.GAP, 0));
        stats.setOpaque(false);
        stats.add(total); stats.add(owing);
        top.addFull(stats).gap(Theme.GAP);
        JPanel sw = new JPanel(new BorderLayout());
        sw.setOpaque(false);
        sw.add(search);
        top.addFull(sw).gap(Theme.GAP);
        body.add(top, BorderLayout.NORTH);

        table.setPageSize(10);
        table.setColumnWidths(170, 120, 220, 130, 140, 90);
        table.onClick(true, (key, c) -> nav.go(Pages.CUSTOMER_DETAILS, key));
        body.add(table, BorderLayout.CENTER);
        Ui.onChangeDebounced(search, 300, this::reload);
    }

    @Override public void focusSearch() { search.requestFocusInWindow(); }
    @Override public void onShow(Object arg) { reload(); }

    private void reload() {
        String q = search.getText();
        load(() -> be.searchCustomers(q), list -> {
            List<Object[]> rows = new ArrayList<>();
            List<String> keys = new ArrayList<>();
            int owingCount = 0;
            for (Customer c : list) {
                rows.add(new Object[]{c.name, c.phone, c.address, Theme.money(c.totalPurchases), Theme.money(c.outstanding), "View"});
                keys.add(c.id);
                if (c.outstanding > 0.005) owingCount++;
            }
            table.setRows(rows, keys);
            total.set(String.valueOf(list.size()), "Registered customers");
            owing.set(String.valueOf(owingCount), "Customers who still owe money");
        });
    }
}
