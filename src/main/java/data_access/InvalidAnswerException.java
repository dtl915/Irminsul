package data_access;

/**
 * Thrown when the model answered, but the answer can't be used: it is empty,
 * or it is not the JSON that was asked for (N6). The gateway then asks again.
 */
class InvalidAnswerException extends Exception {

    /**
     * Creates the exception.
     *
     * @param message what is wrong with the answer
     */
    InvalidAnswerException(String message) {
        super(message);
    }
}
