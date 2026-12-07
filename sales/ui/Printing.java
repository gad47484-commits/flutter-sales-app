package frontend.sales.ui;

import java.awt.Component;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.print.PrinterException;
import javax.swing.JTextArea;

/** Sends a plain-text document to the system print dialog. */
public final class Printing {
    private Printing() {}

    public static void print(Component parent, String title, String text) {
        if (GraphicsEnvironment.isHeadless()) { Dialogs.error(parent, "Printing unavailable", "No display/printing service is available."); return; }
        JTextArea area = new JTextArea(text);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 11));
        try {
            area.print(new java.text.MessageFormat(title), new java.text.MessageFormat("- {0} -"), true, null, null, true);
        } catch (PrinterException e) {
            Dialogs.error(parent, "Printing failed", Async.message(e));
        }
    }
}
