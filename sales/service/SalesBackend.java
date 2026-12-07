package frontend.sales.service;

import frontend.sales.model.Models.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * The ONLY entry point the Sales UI uses to reach the Sales Back-End.
 * Implement this interface with an adapter that delegates to Ali's real backend classes
 * (no SQL and no business rules belong in the UI). All methods may block: the UI calls them off the EDT.
 */
public interface SalesBackend {
    /** True when the data shown is sample data (the UI then displays a visible "demo" banner). */
    boolean isDemo();
    boolean supportsPriceEdit();
    boolean supportsCustomerEdit();

    DashboardStats dashboard() throws BackendException;
    List<Activity> recentActivities(int limit) throws BackendException;

    List<String> categories() throws BackendException;
    List<Product> searchProducts(String query, String category) throws BackendException;

    List<Customer> searchCustomers(String query) throws BackendException;
    Customer getCustomer(String id) throws BackendException;
    Customer addCustomer(String name, String phone, String address, String notes) throws BackendException;
    Customer updateCustomer(String id, String name, String phone, String address, String notes) throws BackendException;

    /** Creates the invoice; customerId == null means Walk-in. Must validate stock, amounts and payment rules. */
    Sale createSale(String customerId, List<SaleLine> lines, double paidAmount, String paymentMethod) throws BackendException;
    List<Sale> listSales(SaleFilter filter) throws BackendException;
    Sale getSale(String id) throws BackendException;
    List<Sale> customerSales(String customerId) throws BackendException;

    void recordPayment(String saleId, double amount, String method, LocalDate date, String notes) throws BackendException;

    /** quantities: productId -> quantity to return. */
    SaleReturn createReturn(String saleId, Map<String, Integer> quantities, String reason) throws BackendException;
    List<SaleReturn> listReturns() throws BackendException;
    SaleReturn getReturn(String id) throws BackendException;
}
