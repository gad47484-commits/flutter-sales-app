package frontend.sales.screens;

import frontend.sales.model.Models.*;
import frontend.sales.service.SalesBackend;
import frontend.sales.ui.*;
import frontend.sales.ui.Widgets.*;
import java.awt.*;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.swing.*;
import javax.swing.border.CompoundBorder;
import javax.swing.border.EmptyBorder;
import javax.swing.border.MatteBorder;

/** Screen 2 – New Sale / POS. */
public class NewSaleScreen extends BasePage {
    private static final Customer WALK_IN = new Customer(null, "Walk-in Customer", "", "", "");
    private static final int CARD_MIN_W = 165;

    private final RoundField search = new RoundField("Search products by name or barcode...", Icons.Type.SEARCH);
    private final JPanel chips = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
    private final JPanel grid = new JPanel(new GridLayout(0, 2, 16, 16));
    private String category;

    private final Map<String, SaleLine> cart = new LinkedHashMap<>();
    private final Map<String, Integer> stock = new HashMap<>();
    private final Map<String, JLabel> rowTotals = new HashMap<>();
    private final VPanel rows = new VPanel();

    private final RoundField customerSearch = new RoundField("Search customer by name or phone...", Icons.Type.SEARCH);
    private final JComboBox<Customer> customer = Ui.combo(new Customer[]{WALK_IN});
    private boolean updatingCustomers;

    private final JComboBox<String> method = Ui.combo(new String[]{"Cash", "Electronic Wallet"});
    private final AppButton fullChip = new AppButton("Full Payment", null, AppButton.Kind.CHIP);
    private final AppButton partialChip = new AppButton("Partial Payment", null, AppButton.Kind.CHIP);
    private final RoundField paid = new RoundField("0.00");
    private final JLabel subtotalLbl = Ui.label("–", Theme.bold(14), Theme.TEXT);
    private final JLabel totalLbl = Ui.label("–", Theme.bold(20), Theme.TEXT);
    private final JLabel remainingLbl = Ui.label("–", Theme.bold(14), Theme.TEXT);
    private final JLabel statusLbl = Ui.label("–", Theme.bold(14), Theme.TEXT2);
    private boolean partialMode, settingPaid;

    private final AppButton confirm = Ui.primary("Confirm Sale", Icons.Type.CHECK);
    private final AppButton clear = Ui.secondary("Clear Cart", Icons.Type.TRASH);
    private final AppButton saveDraft = Ui.secondary("Save Invoice", null);
    private final AppButton resume = Ui.ghost("Resume Draft", null).small();
    private Draft draft;

    private static class Draft {
        List<SaleLine> lines = new ArrayList<>();
        Map<String, Integer> stock = new HashMap<>();
        String customerId, method, paid;
        boolean partial;
    }

    public NewSaleScreen(SalesBackend be, Nav nav) {
        super(be, nav);
        JPanel main = new JPanel(new GridBagLayout());
        main.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.BOTH; g.weighty = 1; g.gridy = 0;
        g.gridx = 0; g.weightx = 1; main.add(buildProductPane(), g);
        g.gridx = 1; g.weightx = 0; g.insets = new Insets(0, Theme.GAP, 0, 0); main.add(buildCheckoutPane(), g);
        body.add(main, BorderLayout.CENTER);

        Ui.onChangeDebounced(search, 250, () -> loadProducts(false));
        search.addActionListener(e -> loadProducts(true));
        Ui.onChangeDebounced(customerSearch, 300, this::loadCustomers);
        Ui.onChange(paid, () -> { if (!settingPaid) updateSummary(); });
        fullChip.addActionListener(e -> setPartial(false));
        partialChip.addActionListener(e -> setPartial(true));
        confirm.addActionListener(e -> checkout());
        clear.addActionListener(e -> clearCart(true));
        saveDraft.addActionListener(e -> saveDraft());
        resume.addActionListener(e -> resumeDraft());
        resume.setVisible(false);
        setPartial(false);
        rebuildCart();
    }

    // ---------- layout ----------

    private JComponent buildProductPane() {
        Card c = new Card(new BorderLayout(0, 14), 18);
        VPanel top = new VPanel();
        top.addFull(Ui.label("New Sale", Theme.bold(22), Theme.TEXT)).gap(2);
        top.addFull(Ui.label("Create a new sales invoice.", Theme.plain(13), Theme.TEXT2)).gap(12);
        top.addFull(search).gap(12);
        chips.setOpaque(false);
        chips.setPreferredSize(new Dimension(100, 36));
        top.addFull(chips);
        c.add(top, BorderLayout.NORTH);

        grid.setOpaque(false);
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.add(grid, BorderLayout.NORTH);
        JScrollPane sp = Ui.scroll(wrap);
        sp.getViewport().addComponentListener(new ComponentAdapter() {
            @Override public void componentResized(ComponentEvent e) {
                int cols = Math.max(1, (sp.getViewport().getWidth() + 16) / (CARD_MIN_W + 16));
                GridLayout gl = (GridLayout) grid.getLayout();
                if (gl.getColumns() != cols) { gl.setColumns(cols); grid.revalidate(); }
            }
        });
        c.add(sp, BorderLayout.CENTER);
        return c;
    }

    private JComponent buildCheckoutPane() {
        VPanel col = new VPanel();

        // customer selection
        Card cc = new Card(new BorderLayout(0, 10), 16);
        cc.add(Ui.label("Customer Selection", Theme.bold(15), Theme.TEXT), BorderLayout.NORTH);
        JPanel cf = new JPanel(new GridLayout(0, 1, 0, 10));
        cf.setOpaque(false);
        cf.add(customerSearch);
        cf.add(customer);
        AppButton walk = Ui.secondary("Walk-in Customer", Icons.Type.USER).small();
        AppButton add = Ui.secondary("Add New Customer", Icons.Type.PLUS).small();
        JPanel cb = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        cb.setOpaque(false);
        cb.add(walk); cb.add(add);
        cf.add(cb);
        cc.add(cf, BorderLayout.CENTER);
        col.addFull(cc).gap(Theme.GAP);
        walk.addActionListener(e -> { customerSearch.setText(""); customer.setSelectedIndex(0); });
        add.addActionListener(e -> CustomerDialog.show(this, be, null, c -> { customerSearch.setText(""); loadCustomers(c.id); }));

        // cart
        Card cart = new Card(new BorderLayout(0, 8), 16);
        JPanel ch = new JPanel(new BorderLayout());
        ch.setOpaque(false);
        ch.add(Ui.label("Shopping Cart", Theme.bold(15), Theme.TEXT), BorderLayout.WEST);
        ch.add(resume, BorderLayout.EAST);
        cart.add(ch, BorderLayout.NORTH);
        JScrollPane rs = Ui.scroll(rows);
        rs.setPreferredSize(new Dimension(380, 270));
        cart.add(rs, BorderLayout.CENTER);
        col.addFull(cart).gap(Theme.GAP);

        // payment + summary
        Card pay = new Card(new BorderLayout(0, 12), 16);
        pay.add(Ui.label("Invoice Summary", Theme.bold(15), Theme.TEXT), BorderLayout.NORTH);
        JPanel pf = new JPanel(new GridLayout(0, 1, 0, 10));
        pf.setOpaque(false);
        pf.add(Ui.labeled("Payment Method", method));
        JPanel modes = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        modes.setOpaque(false);
        modes.add(fullChip); modes.add(partialChip);
        pf.add(modes);
        pf.add(kv("Subtotal", subtotalLbl));
        pf.add(kv("Total Amount", totalLbl));
        paid.setHorizontalAlignment(SwingConstants.RIGHT);
        paid.setPreferredSize(new Dimension(150, Theme.FIELD_H));
        JPanel paidRow = new JPanel(new BorderLayout());
        paidRow.setOpaque(false);
        paidRow.add(Ui.label("Paid Amount", Theme.plain(13), Theme.TEXT2), BorderLayout.WEST);
        paidRow.add(paid, BorderLayout.EAST);
        pf.add(paidRow);
        pf.add(kv("Remaining Amount", remainingLbl));
        pf.add(kv("Payment Status", statusLbl));
        pay.add(pf, BorderLayout.CENTER);
        JPanel acts = new JPanel(new GridLayout(1, 3, 8, 0));
        acts.setOpaque(false);
        acts.add(clear); acts.add(saveDraft); acts.add(confirm);
        pay.add(acts, BorderLayout.SOUTH);
        col.addFull(pay);

        JScrollPane sp = Ui.scroll(col);
        sp.setPreferredSize(new Dimension(450, 400));
        sp.setMinimumSize(new Dimension(450, 200));
        return sp;
    }

    private JPanel kv(String label, JLabel value) {
        JPanel r = new JPanel(new BorderLayout());
        r.setOpaque(false);
        r.add(Ui.label(label, Theme.plain(13), Theme.TEXT2), BorderLayout.WEST);
        value.setHorizontalAlignment(SwingConstants.RIGHT);
        r.add(value, BorderLayout.EAST);
        return r;
    }

    // ---------- lifecycle / shortcuts ----------

    @Override public void onShow(Object arg) {
        load(be::categories, this::buildChips);
        loadProducts(false);
        loadCustomers();
    }

    @Override public void focusSearch() { search.requestFocusInWindow(); }
    @Override public void save() { saveDraft(); }

    // ---------- products ----------

    private void buildChips(List<String> cats) {
        chips.removeAll();
        List<String> all = new ArrayList<>();
        all.add(null);
        all.addAll(cats);
        for (String c : all) {
            AppButton b = new AppButton(c == null ? "All" : c, null, AppButton.Kind.CHIP);
            b.setChipSelected(java.util.Objects.equals(c, category));
            b.addActionListener(e -> { category = c; buildChips(cats); loadProducts(false); });
            chips.add(b);
        }
        chips.revalidate();
        chips.repaint();
    }

    private void loadProducts(boolean autoAdd) {
        String q = search.getText();
        String cat = category;
        load(() -> be.searchProducts(q, cat), list -> {
            grid.removeAll();
            if (list.isEmpty()) {
                JLabel none = Ui.label("No products found.", Theme.plain(14), Theme.TEXT2);
                grid.add(none);
            }
            for (Product p : list) grid.add(productCard(p));
            grid.revalidate();
            grid.repaint();
            if (autoAdd && !q.trim().isEmpty()) {
                Product hit = null;
                for (Product p : list) if (p.code.equalsIgnoreCase(q.trim())) hit = p;
                if (hit == null && list.size() == 1) hit = list.get(0);
                if (hit != null) { addToCart(hit); search.setText(""); }
            }
        });
    }

    private JComponent productCard(Product p) {
        Card c = new Card(new BorderLayout(0, 10), 14);
        JPanel t = new JPanel(new GridLayout(0, 1, 0, 3));
        t.setOpaque(false);
        JLabel name = Ui.label(p.name, Theme.bold(14), Theme.TEXT);
        name.setToolTipText(p.name);
        t.add(name);
        t.add(Ui.label(p.code, Theme.plain(11), Theme.TEXT2));
        boolean out = p.stock <= 0;
        Color sc = out ? Theme.DANGER : p.stock <= 5 ? Theme.WARNING : Theme.SUCCESS;
        t.add(Ui.label(out ? "Out of stock" : (p.stock <= 5 ? "Low stock: " : "In stock: ") + p.stock + " " + p.unit, Theme.bold(12), sc));
        c.add(t, BorderLayout.CENTER);
        JPanel b = new JPanel(new BorderLayout(6, 0));
        b.setOpaque(false);
        b.add(Ui.label(Theme.money(p.price), Theme.bold(14), Theme.ACCENT), BorderLayout.CENTER);
        AppButton add = Ui.primary(out ? "Unavailable" : "Add", out ? null : Icons.Type.PLUS).small();
        add.setEnabled(!out);
        add.addActionListener(e -> addToCart(p));
        b.add(add, BorderLayout.EAST);
        c.add(b, BorderLayout.SOUTH);
        return c;
    }

    // ---------- cart ----------

    private void addToCart(Product p) {
        SaleLine l = cart.get(p.id);
        int cur = l == null ? 0 : l.qty;
        if (p.stock <= 0 || cur + 1 > p.stock) {
            Dialogs.warning(this, "Not enough stock", p.name + ": only " + p.stock + " " + p.unit + " available" + (cur > 0 ? " (" + cur + " already in the cart)." : "."));
            return;
        }
        if (l == null) { cart.put(p.id, new SaleLine(p.id, p.code, p.name, p.unit, 1, p.price)); stock.put(p.id, p.stock); }
        else { l.qty++; stock.put(p.id, p.stock); }
        rebuildCart();
    }

    private void rebuildCart() {
        rows.removeAll();
        rowTotals.clear();
        if (cart.isEmpty()) {
            JLabel empty = Ui.label("<html><div style='text-align:center'>Your cart is empty.<br>Add products from the list.</div></html>", Theme.plain(13), Theme.TEXT2);
            empty.setHorizontalAlignment(SwingConstants.CENTER);
            empty.setIcon(Icons.of(Icons.Type.CART, 36, new Color(0xC3CDD4)));
            empty.setVerticalTextPosition(SwingConstants.BOTTOM);
            empty.setHorizontalTextPosition(SwingConstants.CENTER);
            empty.setIconTextGap(10);
            empty.setBorder(new EmptyBorder(50, 0, 50, 0));
            rows.addFull(empty);
        } else {
            for (SaleLine l : cart.values()) rows.addFull(cartRow(l));
        }
        rows.revalidate();
        rows.repaint();
        updateSummary();
    }

    private JComponent cartRow(SaleLine l) {
        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.setOpaque(false);
        p.setBorder(new CompoundBorder(new MatteBorder(0, 0, 1, 0, Theme.BORDER), new EmptyBorder(10, 0, 10, 0)));
        JPanel head = new JPanel(new BorderLayout(8, 0));
        head.setOpaque(false);
        head.add(Ui.label("<html><b>" + esc(l.name) + "</b><br><span style='color:#778692;font-size:10px'>" + esc(l.code) + " · " + esc(l.unit) + "</span></html>", Theme.plain(13), Theme.TEXT), BorderLayout.CENTER);
        AppButton rm = new AppButton("", Icons.Type.TRASH, AppButton.Kind.GHOST).small();
        rm.setToolTipText("Remove from cart");
        rm.addActionListener(e -> { cart.remove(l.productId); stock.remove(l.productId); rebuildCart(); });
        head.add(rm, BorderLayout.EAST);
        p.add(head, BorderLayout.NORTH);

        QtyStepper st = new QtyStepper(l.qty, 1, stock.getOrDefault(l.productId, l.qty));
        JLabel total = Ui.label(Theme.money(l.total()), Theme.bold(14), Theme.TEXT);
        total.setHorizontalAlignment(SwingConstants.RIGHT);
        total.setPreferredSize(new Dimension(110, 32));
        rowTotals.put(l.productId, total);
        st.onChange(v -> { l.qty = v; total.setText(Theme.money(l.total())); updateSummary(); });
        st.onInvalid(m -> Dialogs.warning(this, "Invalid quantity", m));

        RoundField price = new RoundField(null);
        price.setText(String.format("%.2f", l.unitPrice));
        price.setPreferredSize(new Dimension(96, 32));
        price.setHorizontalAlignment(SwingConstants.RIGHT);
        price.setEditable(be.supportsPriceEdit());
        Runnable commit = () -> {
            try {
                double v = Ui.parseMoney(price.getText());
                if (v <= 0) throw new NumberFormatException();
                l.unitPrice = v;
                price.setText(String.format("%.2f", v));
                total.setText(Theme.money(l.total()));
                updateSummary();
            } catch (NumberFormatException ex) {
                price.setText(String.format("%.2f", l.unitPrice));
                Dialogs.warning(this, "Invalid price", "The unit price must be a number greater than zero.");
            }
        };
        price.addActionListener(e -> commit.run());
        price.addFocusListener(new FocusAdapter() {
            @Override public void focusLost(FocusEvent e) { if (be.supportsPriceEdit() && !isSame(price, l)) commit.run(); }
        });
        p.add(Ui.gridRow(10, new double[]{0, 0, 1}, Ui.labeled("Quantity", st), Ui.labeled("Unit Price", price), Ui.labeled("Total", total)), BorderLayout.CENTER);
        return p;
    }

    private static boolean isSame(RoundField f, SaleLine l) {
        try { return Math.abs(Ui.parseMoney(f.getText()) - l.unitPrice) < 0.0001; } catch (NumberFormatException e) { return false; }
    }

    private static String esc(String s) { return s.replace("&", "&amp;").replace("<", "&lt;"); }

    private double cartTotal() { double t = 0; for (SaleLine l : cart.values()) t += l.total(); return t; }

    private int unitCount() { int n = 0; for (SaleLine l : cart.values()) n += l.qty; return n; }

    private void clearCart(boolean ask) {
        if (cart.isEmpty()) return;
        if (ask && !Dialogs.confirm(this, "Clear cart", "Remove all products from the cart?", null, "Clear Cart", Dialogs.Kind.DANGER)) return;
        cart.clear();
        stock.clear();
        rebuildCart();
    }

    // ---------- payment ----------

    private void setPartial(boolean b) {
        partialMode = b;
        fullChip.setChipSelected(!b);
        partialChip.setChipSelected(b);
        paid.setEnabled(b);
        updateSummary();
    }

    private double paidValue() {
        try { return Ui.parseMoney(paid.getText()); } catch (NumberFormatException e) { return Double.NaN; }
    }

    private void updateSummary() {
        double total = cartTotal();
        if (!partialMode) {
            settingPaid = true;
            paid.setText(String.format("%.2f", total));
            settingPaid = false;
        }
        double p = paidValue();
        boolean ok = !Double.isNaN(p) && p >= 0;
        subtotalLbl.setText(Theme.money(total));
        totalLbl.setText(Theme.money(total));
        paid.setInvalid(partialMode && (!ok || p > total + 0.005));
        double rem = Math.max(0, total - (ok ? p : 0));
        remainingLbl.setText(Theme.money(rem));
        remainingLbl.setForeground(rem > 0.005 ? Theme.DANGER : Theme.TEXT);
        String st = cart.isEmpty() ? "—" : rem <= 0.005 ? "Paid" : (ok && p > 0.005 ? "Partial" : "Unpaid");
        statusLbl.setText(st);
        statusLbl.setForeground(cart.isEmpty() ? Theme.TEXT2 : Theme.statusColor(st));
    }

    // ---------- checkout ----------

    private Customer selectedCustomer() {
        Customer c = (Customer) customer.getSelectedItem();
        return c == null ? WALK_IN : c;
    }

    private void checkout() {
        if (cart.isEmpty()) { Dialogs.warning(this, "Cart is empty", "Add at least one product before confirming the sale."); return; }
        for (SaleLine l : cart.values()) {
            if (l.qty <= 0) { Dialogs.warning(this, "Invalid quantity", "Quantity for " + l.name + " must be greater than zero."); return; }
            if (l.qty > stock.getOrDefault(l.productId, l.qty)) { Dialogs.warning(this, "Not enough stock", l.name + " exceeds the available stock."); return; }
            if (l.unitPrice <= 0) { Dialogs.warning(this, "Invalid price", "Price for " + l.name + " must be greater than zero."); return; }
        }
        double total = cartTotal(), p = paidValue();
        if (Double.isNaN(p)) { paid.setInvalid(true); Dialogs.warning(this, "Invalid paid amount", "Enter the paid amount as a number."); return; }
        if (p < 0) { paid.setInvalid(true); Dialogs.warning(this, "Invalid paid amount", "The paid amount cannot be negative."); return; }
        if (p > total + 0.005) { paid.setInvalid(true); Dialogs.warning(this, "Invalid paid amount", "The paid amount cannot exceed the invoice total (" + Theme.money(total) + ")."); return; }
        Customer c = selectedCustomer();
        String m = (String) method.getSelectedItem();
        JComponent details = Dialogs.summary("Customer", c.name, "Products", cart.size() + " item(s), " + unitCount() + " unit(s)",
                "Total Amount", Theme.money(total), "Paid Amount", Theme.money(p), "Remaining", Theme.money(Math.max(0, total - p)), "Payment Method", m);
        if (!Dialogs.confirm(this, "Confirm Sale", "Please review the invoice before confirming.", details, "Confirm Sale", Dialogs.Kind.INFO)) return;

        List<SaleLine> lines = new ArrayList<>();
        for (SaleLine l : cart.values()) lines.add(new SaleLine(l.productId, l.code, l.name, l.unit, l.qty, l.unitPrice));
        confirm.setEnabled(false);
        Async.run(() -> be.createSale(c.id, lines, p, m), sale -> {
            confirm.setEnabled(true);
            clearCart(false);
            setPartial(false);
            customerSearch.setText("");
            customer.setSelectedIndex(0);
            loadProducts(false);
            loadCustomers();
            int r = Dialogs.choice(this, Dialogs.Kind.SUCCESS, "Sale completed", "Invoice " + sale.id + " was created successfully.\nTotal: " + Theme.money(sale.total()) + ".",
                    null, "New Sale", "Print Invoice", "View Sale Details");
            if (r == 1) { Printing.print(this, "Invoice " + sale.id, ReceiptText.invoice(sale)); }
            if (r == 2) nav.go(Pages.DETAILS, sale.id);
        }, ex -> { confirm.setEnabled(true); Dialogs.error(this, "Sale not completed", Async.message(ex) + "\n\nThe cart was kept so you can fix the problem and retry."); });
    }

    // ---------- drafts (kept in memory for this session only) ----------

    private void saveDraft() {
        if (cart.isEmpty()) { Dialogs.warning(this, "Cart is empty", "There is nothing to save yet."); return; }
        Draft d = new Draft();
        for (SaleLine l : cart.values()) d.lines.add(new SaleLine(l.productId, l.code, l.name, l.unit, l.qty, l.unitPrice));
        d.stock.putAll(stock);
        d.customerId = selectedCustomer().id;
        d.method = (String) method.getSelectedItem();
        d.partial = partialMode;
        d.paid = paid.getText();
        draft = d;
        clearCart(false);
        resume.setVisible(true);
        Dialogs.success(this, "Invoice saved as draft", "The cart was saved for this session. Use \"Resume Draft\" to continue.\nNo invoice number is issued until the sale is confirmed.");
    }

    private void resumeDraft() {
        if (draft == null) return;
        if (!cart.isEmpty() && !Dialogs.confirm(this, "Replace current cart", "Resuming the draft replaces the products currently in the cart.", null, "Resume Draft", Dialogs.Kind.WARNING)) return;
        cart.clear();
        stock.clear();
        for (SaleLine l : draft.lines) cart.put(l.productId, new SaleLine(l.productId, l.code, l.name, l.unit, l.qty, l.unitPrice));
        stock.putAll(draft.stock);
        method.setSelectedItem(draft.method);
        for (int i = 0; i < customer.getItemCount(); i++) {
            Customer c = customer.getItemAt(i);
            if (java.util.Objects.equals(c.id, draft.customerId)) customer.setSelectedIndex(i);
        }
        setPartial(draft.partial);
        if (draft.partial) { settingPaid = true; paid.setText(draft.paid); settingPaid = false; }
        draft = null;
        resume.setVisible(false);
        rebuildCart();
    }

    // ---------- customers ----------

    private void loadCustomers() { loadCustomers(null); }

    private void loadCustomers(String selectId) {
        String q = customerSearch.getText();
        Customer cur = (Customer) customer.getSelectedItem();
        String keep = selectId != null ? selectId : cur == null ? null : cur.id;
        load(() -> be.searchCustomers(q), list -> {
            updatingCustomers = true;
            DefaultComboBoxModel<Customer> m = new DefaultComboBoxModel<>();
            m.addElement(WALK_IN);
            Customer sel = WALK_IN;
            for (Customer c : list) { m.addElement(c); if (keep != null && keep.equals(c.id)) sel = c; }
            customer.setModel(m);
            customer.setSelectedItem(sel);
            updatingCustomers = false;
        });
    }
}
