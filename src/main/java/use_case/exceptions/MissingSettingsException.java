package use_case.exceptions;

public class MissingSettingsException extends RuntimeException {

    public MissingSettingsException(String message) {
        super(message);
    }

}
