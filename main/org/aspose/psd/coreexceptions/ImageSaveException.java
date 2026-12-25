package org.aspose.psd.coreexceptions;

/**
 * The exception thrown when saving an image fails.
 */
public class ImageSaveException extends ImageException {

    /**
     * Initializes the exception with a description of the failure.
     *
     * @param message the detail message.
     */
    public ImageSaveException(String message) {
        super(message);
    }

    /**
     * Initializes the exception with a description and the underlying error.
     *
     * @param message the detail message.
     * @param innerException the cause of the exception.
     */
    public ImageSaveException(String message, Exception innerException) {
        super(message, innerException);
    }
}
