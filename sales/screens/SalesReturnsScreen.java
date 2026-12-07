package frontend.sales.screens;

import frontend.sales.model.Models.*;
import frontend.sales.service.SalesBackend;
import frontend.sales.ui.*;
import frontend.sales.ui.DataTable.Col;
import frontend.sales.ui.Widgets.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.*;

/** Screen 8 – Sales Returns (create a return from a previous invoice + list of previous returns). */
public class SalesReturnsScreen extends BasePage {
    private final RoundField invoiceField = new RoundField("Search Invoice Number...", Icons.Type.SEARCH);
    private final InfoCard invoiceInfo = new InfoCard("Invoice", 4);
    private final JPanel grid = new JPanel(new GridBagLayout());
    private final JComboBox<String> reason = Ui.combo(new String[]{"Damaged Product", "Wrong Product", "Customer Request", "Other"});
    private final RoundField otherReason = new RoundField("Describe the reason...");
    private final KeyValueCard refund = new KeyValueCard("Refund Summary");
    private final VPanel formArea = new VPanel();
    private final DataTable returns = new DataTable(new String[]{"Return ID", "Invoice", "Customer", "Date", "Refund Amount", "Status", "Action"},
            new Col[]{Col.TEXT, Col.TEXT, Col.TEXT, Col.TEXT, Col.MONEY, Col.BADGE, Col.ACTION}, "No returns have been created yet.");
    private final AppButton confirm = Ui.primary("Confirm Return", Icons.Type.CHECK);
    private final Map<String, QtyStepper> steppers = new LinkedHashMap<>();
    private final Map<String, JLabel> refundLabels = new LinkedHashMap<>();
    private Sale current;

    public SalesReturnsScreen(SalesBackend be, Nav nav) {
        super(be, nav);
        body.add(Widgets.header("Sales Returns", "Create and manage sales returns."), BorderLayout.NORTH);
        VPanel col = new VPanel();

        AppButton find = Ui.primary("Find Invoice", Icons.Type.SEARCH);
        Card search = new Card(new BorderLayout(12, 0), 16);
        search.add(invoiceField, BorderLayout.CENTER);
        search.add(find, BorderLayout.EAST);
        col.addFull(search).gap(Theme.GAP);

        formArea.addFull(invoiceInfo).gap(Theme.GAP);
        Card products = new Card(new BorderLayout(0, 10), 18);
        products.add(Widgets.sectionTitle("Returned Products"), BorderLayout.NORTH);
        grid.setOpaque(false);
        products.add(grid, BorderLayout.CENTER);
        formArea.addFull(products).gap(Theme.GAP);

        Card reasonCard = new Card(new BorderLayout(0, 12), 20);
        reasonCard.add(Ui.label("Return Reason", Theme.bold(15), Theme.TEXT), BorderLayout.NORTH);
        JPanel rf = new JPanel(new GridLayout(0, 1, 0, 10));
        rf.setOpaque(false);
        rf.add(reason);
        otherReason.setVisible(false);
        rf.add(otherReason);
        JPanel rw = new JPanel(new BorderLayout());
        rw.setOpaque(false);
        rw.add(rf, BorderLayout.NORTH);
        reasonCard.add(rw, BorderLayout.CENTER);
        JPanel two = new JPanel(new GridLayout(1, 2, Theme.GAP, 0));
        two.setOpaque(false);
        two.add(reasonCard);
        two.add(refund);
        formArea.addFull(two).gap(Theme.GAP);

        AppButton cancel = Ui.secondary("Cancel Return", Icons.Type.MINUS);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);
        actions.add(cancel);
        actions.add(confirm);
        formArea.addFull(actions).gap(Theme.PAD);
        formArea.setVisible(false);
        col.addFull(formArea);

        col.addFull(Widgets.sectionTitle("Previous Returns")).gap(10);
        returns.setAutoHeight(6);
        returns.setColumnWidths(100, 100, 160, 110, 120, 100, 80);
        returns.onClick(true, (key, c) -> nav.go(Pages.RETURN_DETAILS, key));
        col.addFull(returns);
        body.add(Ui.scroll(col), BorderLayout.CENTER);

        find.addActionListener(e -> findInvoice());
        invoiceField.addActionListener(e -> findInvoice());
        reason.addActionListener(e -> { otherReason.setVisible("Other".equals(reason.getSelectedItem())); formArea.revalidate(); });
        cancel.addActionListener(e -> resetQuantities());
        confirm.addActionListener(e -> confirmReturn());
    }

    @Override public void focusSearch() { invoiceField.requestFocusInWindow(); }
    @Override public void save() { if (formArea.isVisible()) confirmReturn(); }

    @Override public void onShow(Object arg) {
        loadReturns();
        if (arg instanceof String) { invoiceField.setText((String) arg); findInvoice(); }
    }

    private void loadReturns() {
        load(be::listReturns, list -> {
            List<Object[]> rows = new ArrayList<>();
            List<String> keys = new ArrayList<>();
            for (SaleReturn r : list) {
                rows.add(new Object[]{r.id, r.saleId, r.customerName, Theme.DATE.format(r.date), Theme.money(r.totalRefund()), r.status, "View"});
                keys.add(r.id);
            }
            returns.setRows(rows, keys);
        });
    }

    private void findInvoice() {
        String id = invoiceField.getText().trim();
        if (id.isEmpty()) { Dialogs.warning(this, "Invoice number required", "Enter an invoice number to search."); return; }
        load(() -> be.getSale(id), this::showInvoice);
    }

    private void showInvoice(Sale s) {
        current = s;
        invoiceInfo.set("Invoice Number", s.id, "Customer", s.customerName, "Invoice Date", Theme.DATE.format(s.date), "Invoice Total", Theme.money(s.total()));
        buildProducts(s);
        reason.setSelectedIndex(0);
        otherReason.setText("");
        formArea.setVisible(true);
        updateSummary();
        revalidate();
    }

    private void buildProducts(Sale s) {
        grid.removeAll();
        steppers.clear();
        refundLabels.clear();
        String[] heads = {"Product", "Sold Qty", "Prev. Returned", "Available", "Return Qty", "Unit Price", "Refund Amount"};
        double[] w = {3, 1, 1, 1, 0, 1.2, 1.3};
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.HORIZONTAL;
        g.insets = new Insets(6, 8, 6, 8);
        g.gridy = 0;
        for (int i = 0; i < heads.length; i++) {
            g.gridx = i; g.weightx = w[i];
            g.anchor = i == 0 ? GridBagConstraints.WEST : GridBagConstraints.EAST;
            JLabel hl = Ui.label(heads[i], Theme.bold(12), Theme.TEXT2);
            if (i > 0) hl.setHorizontalAlignment(SwingConstants.RIGHT);
            grid.add(hl, g);
        }
        int row = 1;
        for (SaleLine l : s.lines) {
            int available = l.qty - l.returned;
            g.gridy = row++;
            Component[] cells = new Component[7];
            JLabel name = Ui.label("<html>" + esc(l.name) + "<br><span style='color:#778692;font-size:10px'>" + esc(l.code) + "</span></html>", Theme.bold(13), Theme.TEXT);
            cells[0] = name;
            cells[1] = Ui.label(String.valueOf(l.qty), Theme.plain(13), Theme.TEXT);
            cells[2] = Ui.label(String.valueOf(l.returned), Theme.plain(13), Theme.TEXT);
            cells[3] = Ui.label(String.valueOf(available), Theme.bold(13), available > 0 ? Theme.SUCCESS : Theme.DANGER);
            JLabel ref = Ui.label(Theme.money(0), Theme.bold(13), Theme.TEXT);
            if (available > 0) {
                QtyStepper st = new QtyStepper(0, 0, available);
                st.onChange(v -> { ref.setText(Theme.money(v * l.unitPrice)); updateSummary(); });
                st.onInvalid(m -> Dialogs.warning(this, "Invalid return quantity", m + " (available to return: " + available + ")"));
                steppers.put(l.productId, st);
                cells[4] = st;
            } else {
                cells[4] = Ui.label("Fully returned", Theme.plain(12), Theme.TEXT2);
            }
            cells[5] = Ui.label(Theme.money(l.unitPrice), Theme.plain(13), Theme.TEXT);
            cells[6] = ref;
            refundLabels.put(l.productId, ref);
            for (int i = 0; i < cells.length; i++) {
                g.gridx = i; g.weightx = w[i];
                g.anchor = i == 0 ? GridBagConstraints.WEST : GridBagConstraints.EAST;
                if (cells[i] instanceof JLabel && i > 0) ((JLabel) cells[i]).setHorizontalAlignment(SwingConstants.RIGHT);
                grid.add(cells[i], g);
            }
        }
        grid.revalidate();
        grid.repaint();
    }

    private static String esc(String s) { return s.replace("&", "&amp;").replace("<", "&lt;"); }

    private void resetQuantities() {
        if (current != null) buildProducts(current);
        updateSummary();
    }

    private Map<String, Integer> selected() {
        Map<String, Integer> m = new LinkedHashMap<>();
        for (Map.Entry<String, QtyStepper> e : steppers.entrySet()) if (e.getValue().getValue() > 0) m.put(e.getKey(), e.getValue().getValue());
        return m;
    }

    private double refundTotal(Map<String, Integer> sel) {
        double t = 0;
        if (current != null) for (SaleLine l : current.lines) if (sel.containsKey(l.productId)) t += sel.get(l.productId) * l.unitPrice;
        return t;
    }

    private void updateSummary() {
        Map<String, Integer> sel = selected();
        int qty = 0;
        for (int v : sel.values()) qty += v;
        refund.reset();
        refund.add("Selected Products", String.valueOf(sel.size()), null, false);
        refund.add("Total Return Quantity", String.valueOf(qty), null, false);
        refund.add("Refund Amount", Theme.money(refundTotal(sel)), Theme.DANGER, true);
        refund.done();
    }

    private void confirmReturn() {
        if (current == null) return;
        Map<String, Integer> sel = selected();
        if (sel.isEmpty()) { Dialogs.warning(this, "Nothing selected", "Enter a return quantity for at least one product."); return; }
        String why = (String) reason.getSelectedItem();
        if ("Other".equals(why)) {
            why = otherReason.getText().trim();
            if (why.isEmpty()) { otherReason.setInvalid(true); Dialogs.warning(this, "Reason required", "Please describe the reason for the return."); return; }
        }
        otherReason.setInvalid(false);
        List<String> parts = new ArrayList<>();
        for (SaleLine l : current.lines) if (sel.containsKey(l.productId)) { parts.add(l.name + "  ×" + sel.get(l.productId)); }
        String[] kv = new String[parts.size() * 2 + 6];
        int i = 0;
        for (String p : parts) { kv[i++] = i == 1 ? "Products" : ""; kv[i++] = p; }
        kv[i++] = "Invoice"; kv[i++] = current.id;
        kv[i++] = "Reason"; kv[i++] = why;
        kv[i++] = "Refund Amount"; kv[i++] = Theme.money(refundTotal(sel));
        final String reasonText = why;
        if (!Dialogs.confirm(this, "Confirm Return", "This will create the return and refund the customer.", Dialogs.summary(kv), "Confirm Return", Dialogs.Kind.DANGER)) return;
        confirm.setEnabled(false);
        String saleId = current.id;
        Async.run(() -> be.createReturn(saleId, sel, reasonText), r -> {
            confirm.setEnabled(true);
            int c = Dialogs.choice(this, Dialogs.Kind.SUCCESS, "Return completed",
                    "Return " + r.id + " was created. Refund amount: " + Theme.money(r.totalRefund()) + ".", null, "Close", "View Return Details");
            loadReturns();
            Async.run(() -> be.getSale(saleId), this::showInvoice, ex -> {});
            if (c == 1) nav.go(Pages.RETURN_DETAILS, r.id);
        }, ex -> { confirm.setEnabled(true); Dialogs.error(this, "Return failed", Async.message(ex)); });
    }
}
