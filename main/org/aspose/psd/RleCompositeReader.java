package org.aspose.psd.composite;

import org.aspose.psd.PsdImage;

/**
 * Reads RLE-compressed composite image data and validates row structures.
 */
public class RleCompositeReader {
    private final PsdImage image;

    /**
     * Constructs a new {@code RleCompositeReader} for the specified PSD image.
     *
     * @param image the PSD image to read; must not be {@code null}
     */
    public RleCompositeReader(PsdImage image) {
        if (image == null) {
            throw new IllegalArgumentException("image must not be null");
        }
        this.image = image;
    }

    /**
     * Validates that each row of the RLE‑compressed composite data is well‑formed.
     * This placeholder implementation performs basic sanity checks; detailed decoding
     * is omitted. It ensures that merged image data is present; a full implementation
     * would parse the RLE row length tables and verify each row.
     *
     * @throws IllegalStateException if validation fails
     */
    public void validateRows() {
        if (!image.hasMergedImageData()) {
            throw new IllegalStateException("Image does not contain merged image data.");
        }
        // Additional validation logic can be added here.
    }
}
