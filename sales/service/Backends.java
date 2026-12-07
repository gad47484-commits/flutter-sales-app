package frontend.sales.service;

/**
 * Single place that decides which backend the UI talks to.
 * TODO(integration): after merging origin/feature/sales-backend, create a RealSalesBackend (adapter that
 * calls the backend services and maps their entities to frontend.sales.model.Models) and return it here.
 */
public final class Backends {
    private Backends() {}

    public static SalesBackend create() {
        return new DemoSalesBackend();
    }
}
