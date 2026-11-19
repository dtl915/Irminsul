package use_case.exceptions;

/** Thrown when calling an LLM service but Settings is not configured. */
public class MissingSettingsException extends RuntimeException {

    /**
     * Creates the exception.
     *
     * @param message a description of what is missing
     */
    public MissingSettingsException(String message) {
        super(message);
    }

}
