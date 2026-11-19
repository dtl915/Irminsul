package use_case.exceptions;

public class LLMException extends RuntimeException {
    public LLMException(String message, Throwable cause) {
        super(message, cause);
    }
}
