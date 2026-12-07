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

/** Screen 9 – Return Details. */
public class ReturnDetailsScreen extends BasePage {
    private final InfoCard info = new InfoCard("Return Information", 3);
    private final DataTable items = new DataTable(new String[]{"Product Name", "Quantity", "Unit Price", "Refund Amount"},
            new Col[]{Col.TEXT, Col.NUM, Col.MONEY, Col.MONEY}, "This return has no items.");
    private final KeyValueCard summary = new KeyValueCard("Refund Summary");
    private SaleReturn current;

    public ReturnDetailsScreen(SalesBackend be, Nav nav) {
        super(be, nav);
        AppButton back = Ui.secondary("Back to Sales Returns", Icons.Type.BACK);
        back.addActionListener(e -> nav.go(Pages.RETURNS, null));
        body.add(Widgets.header("Return Details", "Items returned and the refunded amount.", back), BorderLayout.NORTH);

        VPanel col = new VPanel();
        col.addFull(info).gap(Theme.PAD);
        col.addFull(Widgets.sectionTitle("Returned Items")).gap(10);
        items.setAutoHeight(8);
        col.addFull(items).gap(Theme.PAD);

        JPanel two = new JPanel(new GridLayout(1, 2, Theme.GAP, 0));
        two.setOpaque(false);
        two.add(summary);
        JPanel filler = new JPanel();
        filler.setOpaque(false);
        two.add(filler);
        col.addFull(two).gap(Theme.PAD);

        AppButton print = Ui.secondary("Print Return Receipt", Icons.Type.PRINT);
        AppButton orig = Ui.primary("View Original Invoice", Icons.Type.RECEIPT);
        AppButton back2 = Ui.secondary("Back to Sales Returns", Icons.Type.BACK);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        actions.setOpaque(false);
        actions.add(orig); actions.add(print); actions.add(back2);
        col.addFull(actions);
        body.add(Ui.scroll(col), BorderLayout.CENTER);

        print.addActionListener(e -> { if (current != null) Printing.print(this, "Return " + current.id, ReceiptText.ret(current)); });
        orig.addActionListener(e -> { if (current != null) nav.go(Pages.DETAILS, current.saleId); });
        back2.addActionListener(e -> nav.go(Pages.RETURNS, null));
    }

    @Override public void onShow(Object arg) {
        if (!(arg instanceof String)) return;
        String id = (String) arg;
        load(() -> be.getReturn(id), r -> {
            current = r;
            info.set("Return ID", r.id, "Original Invoice ID", r.saleId, "Customer", r.customerName,
                    "Return Date", Theme.DATE.format(r.date), "Return Status", r.status, "Return Reason", r.reason);
            List<Object[]> rows = new ArrayList<>();
            List<Integer> keys = new ArrayList<>();
            for (ReturnLine l : r.lines) { rows.add(new Object[]{l.name, l.qty, Theme.money(l.unitPrice), Theme.money(l.refund())}); keys.add(keys.size()); }
            items.setRows(rows, keys);
            summary.reset();
            summary.add("Total Returned Items", String.valueOf(r.totalQty()), null, false);
            if (r.refundMethod != null && !r.refundMethod.isEmpty()) summary.add("Refund Method", r.refundMethod, null, false);
            summary.add("Total Refund Amount", Theme.money(r.totalRefund()), Theme.DANGER, true);
            summary.done();
        });
    }
}
