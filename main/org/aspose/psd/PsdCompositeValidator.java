package org.aspose.psd;

import org.aspose.psd.resources.PsdResourceInfo;
import org.aspose.psd.resources.UnknownResource;

import java.io.IOException;

/**
 * Checks availability, format and integrity of the saved composite before export.
 */
public final class PsdCompositeValidator {
    private static final short VERSION_INFO_RESOURCE_ID = 1057;
    private static final int HAS_REAL_MERGED_DATA_OFFSET = 4;

    private PsdCompositeValidator() {
    }

    /**
     * Checks that the document contains three saved 8-bit RGB channels.
     * For Raw data, checks that all three planes fit. For RLE, checks the row lengths
     * and decodes every row, including rows outside the requested area.
     *
     * @param image The document whose saved image will be exported.
     * @return The validated RLE reader for reuse during export, or null for Raw data.
     */
    public static RleCompositeReader validate(PsdImage image) throws IOException {
        for (UnknownResource resource : image.getParsedResources()) {
            if (resource.getResourceId() != VERSION_INFO_RESOURCE_ID) {
                continue;
            }

            byte[] data = resource.getData();
            if (data.length <= HAS_REAL_MERGED_DATA_OFFSET) {
                throw new IOException("Version Info (1057) is missing the hasRealMergedData flag.");
            }

            if (data[HAS_REAL_MERGED_DATA_OFFSET] == 0) {
                throw new IllegalStateException("Version Info (1057) indicates that no merged image is available.");
            }
        }

        if (!image.hasMergedImageData()) {
            throw new IllegalStateException("The Image Data section contains no composite data.");
        }

        if (image.getHeader().getOriginalColorMode() != ColorModes.Rgb) {
            throw new UnsupportedOperationException(
                    "PNG export requires an RGB composite. Found " + image.getHeader().getOriginalColorMode() + " at load time."
            );
        }

        if (image.getColorMode() != ColorModes.Rgb) {
            throw new UnsupportedOperationException(
                    "PNG export requires RGB color mode. Found " + image.getColorMode() + "."
            );
        }

        if (image.getBitsPerChannel() != 8) {
            throw new UnsupportedOperationException(
                    "PNG export requires 8 bits per channel. Found " + image.getBitsPerChannel() + "."
            );
        }

        if (image.getChannelsCount() != 3) {
            throw new UnsupportedOperationException(
                    "PNG export requires three RGB channels. Found " + image.getChannelsCount() + " channels."
            );
        }

        if (image.getCompression() == CompressionMethod.Raw) {
            RawCompositeReader.validateLayout(image);
            return null;
        }

        if (image.getCompression() == CompressionMethod.RLE) {
            RleCompositeReader reader = new RleCompositeReader(image);
            reader.validateRows();
            return reader;
        }

        throw new UnsupportedOperationException(
                "PNG export requires Raw or RLE compression. Found " + image.getCompression() + "."
        );
    }
}
