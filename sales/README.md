# Sales Front-End (Java Swing) – `frontend/sales`

9 screens inside one window: Dashboard, New Sale/POS, Sales History, Sale Details, Customers, Customer Details,
Payments, Sales Returns, Return Details. Package root: `frontend.sales` (Java 11+).

## Run
    javac -d out $(find frontend/sales -name "*.java")      # (Windows: list the files or use your IDE)
    java -cp out frontend.sales.SalesApp
Or from the main app: `new frontend.sales.SalesMainWindow(Backends.create(), userName, onLogout).setVisible(true)`
(or embed the panel `new frontend.sales.SalesShell(...)`).

## Backend integration (the only thing left)
The UI talks ONLY to `service/SalesBackend`. Today `service/Backends.create()` returns `DemoSalesBackend`
(in-memory sample data, a "DEMO DATA" banner is shown). To go live:
1. `git fetch origin && git merge origin/feature/sales-backend`
2. Create `service/RealSalesBackend implements SalesBackend` that calls Ali's classes and maps entities to `model/Models`.
3. Return it from `Backends.create()`. No screen needs to change.

Shortcuts: Ctrl+N new sale, Ctrl+F focus search, Ctrl+S save draft / confirm return, Esc closes dialogs, Enter confirms.
