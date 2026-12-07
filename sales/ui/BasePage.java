package frontend.sales.ui;

import frontend.sales.service.SalesBackend;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.border.EmptyBorder;

/** Common scaffolding for all screens: padding, loading bar and safe async loading with error dialogs. */
public abstract class BasePage extends JPanel implements Page {
    protected final SalesBackend be;
    protected final Nav nav;
    protected final JPanel body = new JPanel(new BorderLayout(0, Theme.PAD));
    private final JProgressBar bar = new JProgressBar();
    private int pending;

    protected BasePage(SalesBackend be, Nav nav) {
        super(new BorderLayout());
        this.be = be;
        this.nav = nav;
        setBackground(Theme.BG);
        body.setOpaque(false);
        body.setBorder(new EmptyBorder(Theme.PAD, Theme.PAD, Theme.PAD, Theme.PAD));
        bar.setIndeterminate(true);
        bar.setBorderPainted(false);
        bar.setForeground(Theme.ACCENT);
        bar.setBackground(Theme.BG);
        bar.setPreferredSize(new Dimension(10, 3));
        bar.setVisible(false);
        add(bar, BorderLayout.NORTH);
        add(body, BorderLayout.CENTER);
    }

    /** Runs a backend call in the background with a loading indicator; errors are shown in a dialog. */
    protected <T> void load(Callable<T> job, Consumer<T> ok) {
        setBusyBar(true);
        Async.run(job, r -> { setBusyBar(false); ok.accept(r); },
                e -> { setBusyBar(false); Dialogs.error(this, "Something went wrong", Async.message(e)); });
    }

    private void setBusyBar(boolean on) {
        pending += on ? 1 : -1;
        bar.setVisible(pending > 0);
    }
}
