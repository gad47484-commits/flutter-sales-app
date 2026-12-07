package frontend.sales.screens;

import frontend.sales.model.Models.Sale;
import frontend.sales.service.SalesBackend;
import frontend.sales.ui.*;
import java.awt.*;
import java.time.LocalDate;
import javax.swing.*;

/** Record Payment dialog with validation and a confirmation step. */
final class PaymentDialog {
    private PaymentDialog() {}

    static void show(Component parent, SalesBackend be, Sale sale, Runnable onSaved) {
        if (sale.remaining() <= 0.005) { Dialogs.info(parent, "Nothing to pay", "Invoice " + sale.id + " is already fully paid."); return; }
        RoundField amount = new RoundField("0.00");
        amount.setText(String.format("%.2f", sale.remaining()));
        JComboBox<String> method = Ui.combo(new String[]{"Cash", "Electronic Wallet"});
        RoundField date = Ui.dateField();
        date.setText(LocalDate.now().toString());
        RoundField notes = new RoundField("Optional notes");

        JPanel info = new JPanel(new GridLayout(0, 2, 12, 8));
        info.setBackground(Theme.BG);
        info.setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        String[][] kv = {{"Invoice Number", sale.id}, {"Customer Name", sale.customerName}, {"Remaining Amount", Theme.money(sale.remaining())}};
        for (String[] x : kv) {
            info.add(Ui.label(x[0], Theme.plain(13), Theme.TEXT2));
            JLabel v = Ui.label(x[1], Theme.bold(13), x[0].startsWith("Remaining") ? Theme.DANGER : Theme.TEXT);
            v.setHorizontalAlignment(SwingConstants.RIGHT);
            info.add(v);
        }
        JPanel form = new JPanel(new GridLayout(0, 1, 0, 12));
        form.setOpaque(false);
        form.add(info);
        form.add(Ui.labeled("Payment Amount *", amount));
        form.add(Ui.gridRow(12, new double[]{1, 1}, Ui.labeled("Payment Method", method), Ui.labeled("Payment Date", date)));
        form.add(Ui.labeled("Notes", notes));

        AppButton cancel = Ui.secondary("Cancel", null);
        AppButton save = Ui.primary("Record Payment", null);
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btns.setOpaque(false);
        btns.add(cancel); btns.add(save);
        JPanel root = new JPanel(new BorderLayout(0, 18));
        root.setOpaque(false);
        root.add(form, BorderLayout.CENTER);
        root.add(btns, BorderLayout.SOUTH);
        JDialog d = Dialogs.form(parent, "Record Payment", root, 460);
        d.getRootPane().setDefaultButton(save);
        cancel.addActionListener(e -> d.dispose());

        save.addActionListener(e -> {
            double a;
            try { a = Ui.parseMoney(amount.getText()); }
            catch (NumberFormatException ex) { amount.setInvalid(true); Dialogs.warning(d.getRootPane(), "Invalid amount", "Enter the payment amount as a number."); return; }
            amount.setInvalid(a <= 0 || a > sale.remaining() + 0.005);
            if (a <= 0) { Dialogs.warning(d.getRootPane(), "Invalid amount", "The payment amount must be greater than zero."); return; }
            if (a > sale.remaining() + 0.005) { Dialogs.warning(d.getRootPane(), "Amount too high", "The payment cannot exceed the remaining amount (" + Theme.money(sale.remaining()) + ")."); return; }
            LocalDate dt = Ui.parseDate(date);
            if (dt == null) { date.setInvalid(true); Dialogs.warning(d.getRootPane(), "Invalid date", "Use the format YYYY-MM-DD."); return; }
            String m = (String) method.getSelectedItem();
            boolean ok = Dialogs.confirm(d.getRootPane(), "Confirm payment", "Record this payment?",
                    Dialogs.summary("Invoice", sale.id, "Amount", Theme.money(a), "Method", m, "Remaining after payment", Theme.money(sale.remaining() - a)),
                    "Record Payment", Dialogs.Kind.INFO);
            if (!ok) return;
            save.setEnabled(false);
            Async.run(() -> { be.recordPayment(sale.id, a, m, dt, notes.getText().trim()); return Boolean.TRUE; },
                    r -> { d.dispose(); Dialogs.success(parent, "Payment recorded", Theme.money(a) + " was recorded for invoice " + sale.id + "."); onSaved.run(); },
                    ex -> { save.setEnabled(true); Dialogs.error(d.getRootPane(), "Payment failed", Async.message(ex)); });
        });
        d.setVisible(true);
    }
}
