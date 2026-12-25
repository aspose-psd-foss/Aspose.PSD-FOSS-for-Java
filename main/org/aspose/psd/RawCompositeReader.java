package org.aspose.psd;

import java.io.IOException;

/**
 * Reads interleaved RGB rows from the three consecutive planes of a Raw RGB8 composite.
 */
public final class RawCompositeReader {

    private RawCompositeReader() {
    }

    /**
     * Checks that the payload contains all three planes. Bytes after the blue plane are ignored.
     *
     * @param image The Raw RGB8 document to check.
     * @return The number of bytes in one channel plane.
     */
    static int validateLayout(PsdImage image) throws IOException {
        // PSD and PSB dimensions fit in int, but their product can exceed the array index range.
        long planeLength = (long) image.getWidth() * image.getHeight();
        long requiredLength = planeLength * 3;
        byte[] compositeData = image.getCompositeData();

        if (compositeData.length < requiredLength) {
            throw new IOException(
                    "Raw RGB8 composite requires at least " + requiredLength + " bytes. Found " + compositeData.length + "."
            );
        }

        return (int) planeLength;
    }

    /**
     * Copies a full row from the red, green and blue planes into consecutive RGB triplets.
     *
     * @param image       The Raw RGB8 document validated for export.
     * @param y           The zero-based row index.
     * @param destination A buffer with at least three bytes per pixel.
     */
    public static void readRow(PsdImage image, int y, byte[] destination) throws IOException {
        int planeLength = validateLayout(image);
        int width = image.getWidth();
        if (y < 0 || y >= image.getHeight()) {
            throw new IndexOutOfBoundsException("Row index y is out of range: " + y);
        }

        if (destination.length < width * 3) {
            throw new IllegalArgumentException("The destination cannot hold a full RGB row.");
        }

        byte[] data = image.getCompositeData();
        int redOffset = y * width;
        int greenOffset = planeLength + redOffset;
        int blueOffset = 2 * planeLength + redOffset;

        for (int x = 0; x < width; x++) {
            destination[3 * x] = data[redOffset + x];
            destination[3 * x + 1] = data[greenOffset + x];
            destination[3 * x + 2] = data[blueOffset + x];
        }
    }
}
