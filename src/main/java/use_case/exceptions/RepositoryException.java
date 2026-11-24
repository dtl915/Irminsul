package use_case.exceptions;

/** Thrown when data cannot be read from or written to storage. */
public class RepositoryException extends RuntimeException {

    /**
     * Creates the exception.
     *
     * @param message a description of the failure
     */
    public RepositoryException(String message) {
        super(message);
    }

    public RepositoryException(String message, Throwable cause) {
        super(message, cause);
    }

}
