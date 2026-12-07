package frontend.sales.screens;

import frontend.sales.model.Models.*;
import frontend.sales.ui.Theme;

/** Plain-text receipts used for printing. */
final class ReceiptText {
    private ReceiptText() {}

    static String invoice(Sale s) {
        StringBuilder b = new StringBuilder();
        b.append("SALES MANAGEMENT SYSTEM\nInvoice ").append(s.id).append("\n");
        b.append("Date: ").append(Theme.DATE.format(s.date)).append("\nCustomer: ").append(s.customerName);
        if (s.customerPhone != null && !s.customerPhone.isEmpty()) b.append(" (").append(s.customerPhone).append(")");
        b.append("\n------------------------------------------------\n");
        for (SaleLine l : s.lines) {
            b.append(String.format("%-24s %3d x %10s = %10s%n", cut(l.name, 24), l.qty, Theme.num(l.unitPrice), Theme.num(l.total())));
        }
        b.append("------------------------------------------------\n");
        b.append(String.format("Total:     %s%nPaid:      %s%nRemaining: %s%nStatus:    %s%n", Theme.money(s.total()), Theme.money(s.paid()), Theme.money(s.remaining()), s.status()));
        return b.toString();
    }

    static String ret(SaleReturn r) {
        StringBuilder b = new StringBuilder();
        b.append("SALES MANAGEMENT SYSTEM\nReturn Receipt ").append(r.id).append("\nOriginal invoice: ").append(r.saleId);
        b.append("\nDate: ").append(Theme.DATE.format(r.date)).append("\nCustomer: ").append(r.customerName).append("\nReason: ").append(r.reason);
        b.append("\n------------------------------------------------\n");
        for (ReturnLine l : r.lines) b.append(String.format("%-24s %3d x %10s = %10s%n", cut(l.name, 24), l.qty, Theme.num(l.unitPrice), Theme.num(l.refund())));
        b.append("------------------------------------------------\nTotal refund: ").append(Theme.money(r.totalRefund())).append("\n");
        return b.toString();
    }

    private static String cut(String s, int n) { return s.length() <= n ? s : s.substring(0, n - 1) + "…"; }
}
