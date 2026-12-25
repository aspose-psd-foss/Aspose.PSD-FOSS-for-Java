package org.aspose.psd.coreexceptions;

/**
 * The exception thrown when an image operation fails.
 */
public class InvalidOperationException extends Exception {
    /**
     * Initializes the exception with a description of the failure.
     *
     * @param message the detail message.
     */
    public InvalidOperationException(String message) {
        super(message);
    }

    /**
     * Initializes the exception with a description and the underlying error.
     *
     * @param message the detail message.
     * @param cause   the underlying cause.
     */
    public InvalidOperationException(String message, Throwable cause) {
        super(message, cause);
    }
}
