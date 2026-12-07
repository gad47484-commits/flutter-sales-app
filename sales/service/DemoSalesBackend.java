package frontend.sales.service;

import frontend.sales.model.Models.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.TextStyle;
import java.util.*;

/**
 * In-memory stand-in used ONLY until the real Sales Back-End adapter is plugged in (see {@link Backends}).
 * It follows the same contract as {@link SalesBackend} so every screen can be exercised end to end.
 * The UI shows a "Demo data" banner whenever this class is active; nothing here is persisted.
 */
public class DemoSalesBackend implements SalesBackend {
    private final List<Product> products = new ArrayList<>();
    private final List<Customer> customers = new ArrayList<>();
    private final List<Sale> sales = new ArrayList<>();
    private final List<SaleReturn> returns = new ArrayList<>();
    private final LinkedList<Activity> activities = new LinkedList<>();
    private int nextSale = 1001, nextReturn = 501, nextCustomer = 1;

    public DemoSalesBackend() { seed(); }

    private void seed() {
        String[][] p = {
            {"Wireless Mouse", "Electronics", "pcs", "249"}, {"USB-C Cable 1m", "Electronics", "pcs", "89"},
            {"Bluetooth Speaker", "Electronics", "pcs", "799"}, {"Power Bank 10000mAh", "Electronics", "pcs", "560"},
            {"Phone Case", "Electronics", "pcs", "120"}, {"Rice 5kg", "Groceries", "bag", "210"},
            {"Olive Oil 1L", "Groceries", "bottle", "320"}, {"Sugar 1kg", "Groceries", "pack", "42"},
            {"Tea Box 100", "Groceries", "box", "95"}, {"Pasta 400g", "Groceries", "pack", "18"},
            {"Notebook A4", "Stationery", "pcs", "35"}, {"Ballpoint Pens x10", "Stationery", "pack", "48"},
            {"Printer Paper A4", "Stationery", "ream", "165"}, {"Stapler", "Stationery", "pcs", "70"},
            {"Desk Lamp", "Home", "pcs", "340"}, {"Storage Box 30L", "Home", "pcs", "185"},
            {"Kitchen Towels x3", "Home", "pack", "60"}, {"Water Bottle 1L", "Home", "pcs", "95"},
            {"Gift Card Holder", "Home", "pcs", "25"}, {"LED Bulb 12W", "Home", "pcs", "45"}};
        for (int i = 0; i < p.length; i++) {
            int stock = i == 17 ? 0 : i == 2 ? 3 : 8 + (i * 7) % 40;
            products.add(new Product("P" + (100 + i), String.format("SKU-%04d", 1000 + i * 13), p[i][0], p[i][1], p[i][2], Double.parseDouble(p[i][3]), stock));
        }
        String[][] c = {{"Ahmed Hassan", "01012345678", "12 Tahrir St, Cairo"}, {"Mona Said", "01123456789", "45 Nile Corniche, Giza"},
            {"Omar Khaled", "01234567890", "7 Gamal Abdel Nasser Rd, Alexandria"}, {"Sara Mahmoud", "01098765432", "21 El-Horreya Ave, Mansoura"},
            {"Youssef Ali", "01155556666", "3 Port Said St, Tanta"}, {"Nour El-Din", "01277778888", "90 Abbas El-Akkad, Nasr City"},
            {"Laila Ibrahim", "01066667777", "15 Sphinx Sq, Mohandessin"}, {"Karim Adel", "01188889999", "8 El-Haram St, Giza"}};
        for (String[] x : c) customers.add(new Customer("C" + (nextCustomer++), x[0], x[1], x[2], ""));
        Random r = new Random(11);
        for (int i = 0; i < 16; i++) {
            Sale s = new Sale();
            s.id = "INV-" + (nextSale++);
            s.date = LocalDate.now().minusDays(i < 4 ? 0 : 1 + r.nextInt(9));
            Customer cu = i % 4 == 3 ? null : customers.get(r.nextInt(customers.size()));
            s.customerId = cu == null ? null : cu.id;
            s.customerName = cu == null ? "Walk-in Customer" : cu.name;
            s.customerPhone = cu == null ? "" : cu.phone;
            Set<Integer> used = new HashSet<>();
            for (int k = 0, n = 1 + r.nextInt(3); k < n; k++) {
                int idx = r.nextInt(products.size());
                if (!used.add(idx)) continue;
                Product pr = products.get(idx);
                s.lines.add(new SaleLine(pr.id, pr.code, pr.name, pr.unit, 1 + r.nextInt(3), pr.price));
            }
            double total = s.total();
            double paid = cu == null || i % 3 == 2 ? total : i % 3 == 0 ? 0 : Math.round(total * 0.4);
            if (paid > 0) s.payments.add(new Payment(s.date, i % 2 == 0 ? "Cash" : "Electronic Wallet", paid, "", ""));
            sales.add(s);
            activities.addFirst(new Activity(s.date.atTime(9 + i % 8, 10 + i), "sale", "Invoice " + s.id + " created for " + s.customerName));
        }
        SaleReturn sr = new SaleReturn();
        Sale src = sales.get(5);
        sr.id = "RET-" + (nextReturn++);
        sr.saleId = src.id; sr.customerName = src.customerName; sr.date = LocalDate.now().minusDays(1);
        sr.reason = "Damaged Product"; sr.status = "Completed"; sr.refundMethod = "Cash";
        SaleLine l = src.lines.get(0);
        l.returned = 1;
        sr.lines.add(new ReturnLine(l.productId, l.code, l.name, 1, l.unitPrice));
        returns.add(sr);
        activities.addFirst(new Activity(LocalDateTime.now().minusHours(3), "return", "Return " + sr.id + " added for invoice " + src.id));
    }

    @Override public boolean isDemo() { return true; }
    @Override public boolean supportsPriceEdit() { return true; }
    @Override public boolean supportsCustomerEdit() { return true; }

    private Customer decorate(Customer c) {
        Customer d = new Customer(c.id, c.name, c.phone, c.address, c.notes);
        for (Sale s : sales) {
            if (!c.id.equals(s.customerId)) continue;
            d.totalPurchases += s.total(); d.totalPaid += s.paid(); d.outstanding += s.remaining(); d.invoices++;
        }
        return d;
    }

    private Sale copy(Sale s) {
        Sale c = new Sale();
        c.id = s.id; c.customerId = s.customerId; c.customerName = s.customerName; c.customerPhone = s.customerPhone; c.date = s.date;
        for (SaleLine l : s.lines) { SaleLine n = new SaleLine(l.productId, l.code, l.name, l.unit, l.qty, l.unitPrice); n.returned = l.returned; c.lines.add(n); }
        for (Payment p : s.payments) c.payments.add(new Payment(p.date, p.method, p.amount, p.reference, p.notes));
        return c;
    }

    private SaleReturn copy(SaleReturn r) {
        SaleReturn c = new SaleReturn();
        c.id = r.id; c.saleId = r.saleId; c.customerName = r.customerName; c.reason = r.reason; c.status = r.status; c.refundMethod = r.refundMethod; c.date = r.date;
        for (ReturnLine l : r.lines) c.lines.add(new ReturnLine(l.productId, l.code, l.name, l.qty, l.unitPrice));
        return c;
    }

    @Override public synchronized DashboardStats dashboard() {
        DashboardStats d = new DashboardStats();
        LocalDate today = LocalDate.now();
        for (Sale s : sales) {
            if (s.date.equals(today)) { d.todaySales += s.total(); d.invoicesToday++; }
            for (Payment p : s.payments) if (p.date.equals(today)) d.paidToday += p.amount;
            d.pending += s.remaining();
            if (s.remaining() > 0.005) d.unpaidInvoices++;
        }
        for (int i = 6; i >= 0; i--) {
            LocalDate day = today.minusDays(i);
            double t = 0;
            for (Sale s : sales) if (s.date.equals(day)) t += s.total();
            d.labels.add(day.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH));
            d.daily.add(t);
        }
        return d;
    }

    @Override public synchronized List<Activity> recentActivities(int limit) {
        List<Activity> l = new ArrayList<>(activities);
        l.sort((a, b) -> b.time.compareTo(a.time));
        return new ArrayList<>(l.subList(0, Math.min(limit, l.size())));
    }

    @Override public synchronized List<String> categories() {
        Set<String> s = new TreeSet<>();
        for (Product p : products) s.add(p.category);
        return new ArrayList<>(s);
    }

    @Override public synchronized List<Product> searchProducts(String q, String category) {
        String k = q == null ? "" : q.trim().toLowerCase();
        List<Product> out = new ArrayList<>();
        for (Product p : products) {
            if (category != null && !category.equals(p.category)) continue;
            if (k.isEmpty() || p.name.toLowerCase().contains(k) || p.code.toLowerCase().contains(k)) {
                out.add(new Product(p.id, p.code, p.name, p.category, p.unit, p.price, p.stock));
            }
        }
        return out;
    }

    @Override public synchronized List<Customer> searchCustomers(String q) {
        String k = q == null ? "" : q.trim().toLowerCase();
        List<Customer> out = new ArrayList<>();
        for (Customer c : customers) {
            if (k.isEmpty() || c.name.toLowerCase().contains(k) || c.phone.contains(k)) out.add(decorate(c));
        }
        return out;
    }

    private Customer find(String id) throws BackendException {
        for (Customer c : customers) if (c.id.equals(id)) return c;
        throw new BackendException("Customer not found.");
    }

    @Override public synchronized Customer getCustomer(String id) throws BackendException { return decorate(find(id)); }

    @Override public synchronized Customer addCustomer(String name, String phone, String address, String notes) throws BackendException {
        for (Customer c : customers) if (c.phone.equals(phone)) throw new BackendException("A customer with this phone number already exists (" + c.name + ").");
        Customer c = new Customer("C" + (nextCustomer++), name, phone, address, notes);
        customers.add(c);
        return decorate(c);
    }

    @Override public synchronized Customer updateCustomer(String id, String name, String phone, String address, String notes) throws BackendException {
        Customer c = find(id);
        for (Customer o : customers) if (o != c && o.phone.equals(phone)) throw new BackendException("Another customer already uses this phone number.");
        c.name = name; c.phone = phone; c.address = address; c.notes = notes;
        for (Sale s : sales) if (id.equals(s.customerId)) { s.customerName = name; s.customerPhone = phone; }
        return decorate(c);
    }

    @Override public synchronized Sale createSale(String customerId, List<SaleLine> lines, double paid, String method) throws BackendException {
        if (lines == null || lines.isEmpty()) throw new BackendException("The cart is empty.");
        Customer cu = customerId == null ? null : find(customerId);
        Sale s = new Sale();
        for (SaleLine l : lines) {
            Product p = null;
            for (Product x : products) if (x.id.equals(l.productId)) p = x;
            if (p == null) throw new BackendException("Product not found: " + l.name);
            if (l.qty <= 0) throw new BackendException("Quantity must be greater than zero for " + l.name + ".");
            if (l.qty > p.stock) throw new BackendException("Insufficient stock for " + p.name + " (available: " + p.stock + ").");
            if (l.unitPrice <= 0) throw new BackendException("Invalid price for " + p.name + ".");
            s.lines.add(new SaleLine(l.productId, p.code, p.name, p.unit, l.qty, l.unitPrice));
        }
        double total = s.total();
        if (paid < 0 || paid > total + 0.005) throw new BackendException("Paid amount must be between 0 and the invoice total.");
        if (cu == null && paid < total - 0.005) throw new BackendException("Walk-in customers must pay the full amount. Select a registered customer for partial payments.");
        for (SaleLine l : s.lines) for (Product x : products) if (x.id.equals(l.productId)) x.stock -= l.qty;
        s.id = "INV-" + (nextSale++);
        s.date = LocalDate.now();
        s.customerId = cu == null ? null : cu.id;
        s.customerName = cu == null ? "Walk-in Customer" : cu.name;
        s.customerPhone = cu == null ? "" : cu.phone;
        if (paid > 0) s.payments.add(new Payment(s.date, method, paid, "", ""));
        sales.add(s);
        activities.addFirst(new Activity(LocalDateTime.now(), "sale", "Invoice " + s.id + " created for " + s.customerName));
        return copy(s);
    }

    @Override public synchronized List<Sale> listSales(SaleFilter f) {
        List<Sale> out = new ArrayList<>();
        for (Sale s : sales) {
            if (f != null) {
                if (has(f.query) && !(s.id.toLowerCase().contains(f.query.trim().toLowerCase()) || s.customerName.toLowerCase().contains(f.query.trim().toLowerCase()))) continue;
                if (has(f.invoiceQuery) && !s.id.toLowerCase().contains(f.invoiceQuery.trim().toLowerCase())) continue;
                if (has(f.customerQuery) && !s.customerName.toLowerCase().contains(f.customerQuery.trim().toLowerCase())) continue;
                if (f.customerId != null && !f.customerId.equals(s.customerId)) continue;
                if (has(f.status) && !f.status.equals(s.status())) continue;
                if (f.from != null && s.date.isBefore(f.from)) continue;
                if (f.to != null && s.date.isAfter(f.to)) continue;
            }
            out.add(copy(s));
        }
        out.sort((a, b) -> b.date.equals(a.date) ? b.id.compareTo(a.id) : b.date.compareTo(a.date));
        return out;
    }

    private static boolean has(String s) { return s != null && !s.trim().isEmpty(); }

    private Sale findSale(String id) throws BackendException {
        String k = id == null ? "" : id.trim();
        for (Sale s : sales) if (s.id.equalsIgnoreCase(k)) return s;
        throw new BackendException("Invoice not found: " + k);
    }

    @Override public synchronized Sale getSale(String id) throws BackendException { return copy(findSale(id)); }

    @Override public synchronized List<Sale> customerSales(String customerId) {
        SaleFilter f = new SaleFilter();
        f.customerId = customerId;
        return listSales(f);
    }

    @Override public synchronized void recordPayment(String saleId, double amount, String method, LocalDate date, String notes) throws BackendException {
        Sale s = findSale(saleId);
        if (amount <= 0) throw new BackendException("Payment amount must be greater than zero.");
        if (amount > s.remaining() + 0.005) throw new BackendException("Payment exceeds the remaining amount (" + String.format("%.2f", s.remaining()) + ").");
        s.payments.add(new Payment(date == null ? LocalDate.now() : date, method, amount, "PAY-" + (s.payments.size() + 1), notes == null ? "" : notes));
        activities.addFirst(new Activity(LocalDateTime.now(), "payment", "Payment of " + String.format("%.2f", amount) + " recorded for " + s.id));
    }

    @Override public synchronized SaleReturn createReturn(String saleId, Map<String, Integer> q, String reason) throws BackendException {
        Sale s = findSale(saleId);
        if (reason == null || reason.trim().isEmpty()) throw new BackendException("Return reason is required.");
        SaleReturn r = new SaleReturn();
        for (SaleLine l : s.lines) {
            Integer n = q.get(l.productId);
            if (n == null || n == 0) continue;
            if (n < 0 || n > l.qty - l.returned) throw new BackendException("Return quantity for " + l.name + " exceeds the allowed quantity.");
            r.lines.add(new ReturnLine(l.productId, l.code, l.name, n, l.unitPrice));
        }
        if (r.lines.isEmpty()) throw new BackendException("Select at least one product to return.");
        for (ReturnLine rl : r.lines) {
            for (SaleLine l : s.lines) if (l.productId.equals(rl.productId)) l.returned += rl.qty;
            for (Product p : products) if (p.id.equals(rl.productId)) p.stock += rl.qty;
        }
        r.id = "RET-" + (nextReturn++);
        r.saleId = s.id; r.customerName = s.customerName; r.date = LocalDate.now();
        r.reason = reason; r.status = "Completed"; r.refundMethod = "Cash";
        returns.add(r);
        activities.addFirst(new Activity(LocalDateTime.now(), "return", "Return " + r.id + " added for invoice " + s.id));
        return copy(r);
    }

    @Override public synchronized List<SaleReturn> listReturns() {
        List<SaleReturn> out = new ArrayList<>();
        for (SaleReturn r : returns) out.add(copy(r));
        Collections.reverse(out);
        return out;
    }

    @Override public synchronized SaleReturn getReturn(String id) throws BackendException {
        for (SaleReturn r : returns) if (r.id.equals(id)) return copy(r);
        throw new BackendException("Return not found: " + id);
    }
}
