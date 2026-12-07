package frontend.sales.screens;

import frontend.sales.model.Models.Customer;
import frontend.sales.service.SalesBackend;
import frontend.sales.ui.*;
import java.awt.*;
import java.util.function.Consumer;
import javax.swing.*;

/** Add / edit customer dialog with validation. */
final class CustomerDialog {
    private CustomerDialog() {}

    static void show(Component parent, SalesBackend be, Customer existing, Consumer<Customer> onSaved) {
        RoundField name = new RoundField("Customer full name");
        RoundField phone = new RoundField("e.g. 01012345678");
        RoundField address = new RoundField("Street, city");
        RoundField notes = new RoundField("Optional notes");
        if (existing != null) { name.setText(existing.name); phone.setText(existing.phone); address.setText(existing.address); notes.setText(existing.notes); }

        JPanel form = new JPanel(new GridLayout(0, 1, 0, 12));
        form.setOpaque(false);
        form.add(Ui.labeled("Full Name *", name));
        form.add(Ui.labeled("Phone Number *", phone));
        form.add(Ui.labeled("Address", address));
        form.add(Ui.labeled("Notes", notes));

        AppButton cancel = Ui.secondary("Cancel", null);
        AppButton save = Ui.primary("Save Customer", null);
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btns.setOpaque(false);
        btns.add(cancel);
        btns.add(save);
        JPanel root = new JPanel(new BorderLayout(0, 18));
        root.setOpaque(false);
        root.add(form, BorderLayout.CENTER);
        root.add(btns, BorderLayout.SOUTH);

        JDialog d = Dialogs.form(parent, existing == null ? "Add New Customer" : "Edit Customer", root, 440);
        d.getRootPane().setDefaultButton(save);
        cancel.addActionListener(e -> d.dispose());
        save.addActionListener(e -> {
            String n = name.getText().trim(), p = phone.getText().trim();
            name.setInvalid(n.isEmpty());
            boolean badPhone = !p.matches("[0-9+\\-\\s]{7,16}");
            phone.setInvalid(badPhone);
            if (n.isEmpty()) { Dialogs.warning(d.getRootPane(), "Missing information", "Please enter the customer's full name."); return; }
            if (badPhone) { Dialogs.warning(d.getRootPane(), "Invalid phone number", "Enter a valid phone number (7–16 digits)."); return; }
            save.setEnabled(false);
            Async.run(() -> existing == null
                            ? be.addCustomer(n, p, address.getText().trim(), notes.getText().trim())
                            : be.updateCustomer(existing.id, n, p, address.getText().trim(), notes.getText().trim()),
                    c -> {
                        d.dispose();
                        Dialogs.success(parent, "Customer saved", c.name + " was saved successfully.");
                        onSaved.accept(c);
                    },
                    ex -> { save.setEnabled(true); Dialogs.error(d.getRootPane(), "Could not save customer", Async.message(ex)); });
        });
        d.setVisible(true);
    }
}
