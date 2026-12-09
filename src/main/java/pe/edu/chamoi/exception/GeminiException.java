package pe.edu.chamoi.exception;

/**
 * Excepción personalizada para errores controlados durante la comunicación con Google Gemini API.
 */
public class GeminiException extends RuntimeException {

    private final int httpStatusCode;
    private final String errorType;
    private final boolean retryable;

    public GeminiException(int httpStatusCode, String errorType, String message, boolean retryable) {
        super(message);
        this.httpStatusCode = httpStatusCode;
        this.errorType = errorType;
        this.retryable = retryable;
    }

    public GeminiException(int httpStatusCode, String errorType, String message, boolean retryable, Throwable cause) {
        super(message, cause);
        this.httpStatusCode = httpStatusCode;
        this.errorType = errorType;
        this.retryable = retryable;
    }

    public int getHttpStatusCode() {
        return httpStatusCode;
    }

    public String getErrorType() {
        return errorType;
    }

    public boolean isRetryable() {
        return retryable;
    }
}
