package frontend.sales.service;

/** Business or connectivity error raised by the backend; the message is shown to the user as-is. */
public class BackendException extends Exception {
    public BackendException(String message) { super(message); }
    public BackendException(String message, Throwable cause) { super(message, cause); }
}
