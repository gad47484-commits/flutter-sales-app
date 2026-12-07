package frontend.sales.ui;

import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import javax.swing.SwingWorker;

/** Runs backend calls off the Event Dispatch Thread and delivers results back on it. */
public final class Async {
    private Async() {}

    public static <T> void run(Callable<T> job, Consumer<T> ok, Consumer<Exception> err) {
        new SwingWorker<T, Void>() {
            @Override protected T doInBackground() throws Exception { return job.call(); }
            @Override protected void done() {
                try {
                    ok.accept(get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    err.accept(e);
                } catch (ExecutionException e) {
                    Throwable c = e.getCause();
                    err.accept(c instanceof Exception ? (Exception) c : new Exception(c));
                }
            }
        }.execute();
    }

    public static String message(Exception e) {
        String m = e.getMessage();
        return (m == null || m.trim().isEmpty()) ? "Unexpected error (" + e.getClass().getSimpleName() + ")." : m;
    }
}
