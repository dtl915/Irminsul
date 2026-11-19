package use_case.exceptions;

/** Thrown when the LLM service fails, even after retries. */
public class LLMException extends RuntimeException {
    /**
     * Creates the exception.
     *
     * @param message a description of the failure
     * @param cause   the underlying error
     */
    public LLMException(String message, Throwable cause) {
        super(message, cause);
    }
}
