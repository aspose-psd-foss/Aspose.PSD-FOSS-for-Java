package org.aspose.psd;

/**
 * Provides the base type for image export options.
 */
public abstract class ImageOptionsBase implements AutoCloseable {
    /**
     * Releases the options. The current options hold no resources.
     */
    @Override
    public void close() {
        // No resources to release.
    }
}
