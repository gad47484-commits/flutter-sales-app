package frontend.sales.model;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * View models used by the Sales UI. The backend adapter maps the real backend entities into these classes,
 * so the screens never depend on backend class names.
 */
public final class Models {
    private Models() {}

    public static class Product {
        public String id, code, name, category, unit;
        public double price;
        public int stock;
        public Product(String id, String code, String name, String category, String unit, double price, int stock) {
            this.id = id; this.code = code; this.name = name; this.category = category; this.unit = unit; this.price = price; this.stock = stock;
        }
    }

    public static class Customer {
        public String id, name, phone, address, notes;
        public double totalPurchases, totalPaid, outstanding;
        public int invoices;
        public Customer(String id, String name, String phone, String address, String notes) {
            this.id = id; this.name = name; this.phone = phone; this.address = address; this.notes = notes;
        }
        @Override public String toString() { return name + (phone == null || phone.isEmpty() ? "" : "  ·  " + phone); }
    }

    public static class SaleLine {
        public String productId, code, name, unit;
        public int qty, returned;
        public double unitPrice;
        public SaleLine(String productId, String code, String name, String unit, int qty, double unitPrice) {
            this.productId = productId; this.code = code; this.name = name; this.unit = unit; this.qty = qty; this.unitPrice = unitPrice;
        }
        public double total() { return qty * unitPrice; }
    }

    public static class Payment {
        public LocalDate date;
        public String method, reference, notes;
        public double amount;
        public Payment(LocalDate date, String method, double amount, String reference, String notes) {
            this.date = date; this.method = method; this.amount = amount; this.reference = reference; this.notes = notes;
        }
    }

    public static class Sale {
        public String id, customerId, customerName, customerPhone;
        public LocalDate date;
        public List<SaleLine> lines = new ArrayList<>();
        public List<Payment> payments = new ArrayList<>();
        public double total() { double t = 0; for (SaleLine l : lines) t += l.total(); return t; }
        public double paid() { double t = 0; for (Payment p : payments) t += p.amount; return t; }
        public double remaining() { return Math.max(0, total() - paid()); }
        public String status() { return remaining() <= 0.005 ? "Paid" : paid() > 0.005 ? "Partial" : "Unpaid"; }
        public LocalDate lastPayment() {
            LocalDate d = null;
            for (Payment p : payments) if (d == null || p.date.isAfter(d)) d = p.date;
            return d;
        }
    }

    public static class ReturnLine {
        public String productId, code, name;
        public int qty;
        public double unitPrice;
        public ReturnLine(String productId, String code, String name, int qty, double unitPrice) {
            this.productId = productId; this.code = code; this.name = name; this.qty = qty; this.unitPrice = unitPrice;
        }
        public double refund() { return qty * unitPrice; }
    }

    public static class SaleReturn {
        public String id, saleId, customerName, reason, status, refundMethod;
        public LocalDate date;
        public List<ReturnLine> lines = new ArrayList<>();
        public int totalQty() { int q = 0; for (ReturnLine l : lines) q += l.qty; return q; }
        public double totalRefund() { double t = 0; for (ReturnLine l : lines) t += l.refund(); return t; }
    }

    public static class Activity {
        public LocalDateTime time;
        public String type, text;
        public Activity(LocalDateTime time, String type, String text) { this.time = time; this.type = type; this.text = text; }
    }

    public static class DashboardStats {
        public double todaySales, paidToday, pending;
        public int invoicesToday, unpaidInvoices;
        public List<String> labels = new ArrayList<>();
        public List<Double> daily = new ArrayList<>();
    }

    public static class SaleFilter {
        public String query, invoiceQuery, customerQuery, customerId, status;
        public LocalDate from, to;
    }
}
