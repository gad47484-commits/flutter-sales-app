package frontend.sales.ui;

/** A screen hosted in the main CardLayout. */
public interface Page {
    /** Called every time the page is shown; arg carries navigation context (e.g. an invoice id). */
    void onShow(Object arg);
    default void focusSearch() {}
    default void save() {}
}
