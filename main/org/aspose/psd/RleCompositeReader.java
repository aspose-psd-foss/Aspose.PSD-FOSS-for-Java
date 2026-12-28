package org.aspose.psd;

import org.aspose.psd.sections.ImageDataStructure;

import java.io.IOException;

/**
 * Reads planar RGB8 PackBits data using a row index and one reusable channel buffer.
 */
public class RleCompositeReader {
    private final PsdImage image;
    private final int[] offsets;
    private final byte[] channelRow;

    /**
     * Checks the parsed length table before allocating the row index and decode buffer.
     *
     * @param image The RGB8 RLE document to read.
     */
    public RleCompositeReader(PsdImage image) throws IOException {
        ImageDataStructure structure = image.getCompositeStructure();
        long[] counts = structure.getRowByteCounts();
        int fieldSize = structure.getRowLengthFieldSize();
        if (counts.length != 3 * image.getHeight() || fieldSize != (image.isPsb() ? Integer.BYTES : Short.BYTES)) {
            throw new IOException("The RLE row table does not match the RGB8 document header.");
        }

        // The header limits height to 300,000. Individual PSB counts can exceed Integer.MAX_VALUE.
        int tableLength = counts.length * fieldSize;
        long end = tableLength;
        byte[] compositeData = image.getCompositeData();

        for (long count : counts) {
            end += count;
            if (end > compositeData.length) {
                throw new IOException("An RLE row extends beyond the Image Data section.");
            }
        }

        if (end != compositeData.length) {
            throw new IOException("The RLE row table leaves unassigned bytes after the last row.");
        }

        this.image = image;
        this.offsets = new int[counts.length + 1];
        this.offsets[0] = tableLength;
        for (int i = 0; i < counts.length; i++) {
            this.offsets[i + 1] = this.offsets[i] + (int) counts[i];
        }

        this.channelRow = new byte[image.getWidth()];
    }

    /**
     * Checks every row in all three planes, including rows outside a requested export area.
     */
    void validateRows() throws IOException {
        for (int i = 0; i < offsets.length - 1; i++) {
            decodeChannelRow(i);
        }
    }

    /**
     * Interleaves the red, green and blue samples of a canvas row into RGB triplets.
     *
     * @param y           The zero-based canvas row.
     * @param destination A buffer with at least three bytes per pixel.
     */
    public void readRow(int y, byte[] destination) throws IOException {
        if (y < 0 || y >= image.getHeight()) {
            throw new IndexOutOfBoundsException("Row index y is out of range: " + y);
        }

        if (destination.length < image.getWidth() * 3) {
            throw new IllegalArgumentException("The destination cannot hold a full RGB row.");
        }

        for (int channel = 0; channel < 3; channel++) {
            decodeChannelRow(channel * image.getHeight() + y);
            for (int x = 0; x < channelRow.length; x++) {
                destination[3 * x + channel] = channelRow[x];
            }
        }
    }

    /**
     * Decodes one table entry into the reusable channel buffer.
     *
     * @param index The row index across the consecutive R, G and B planes.
     */
    private void decodeChannelRow(int index) throws IOException {
        int start = offsets[index];
        int length = offsets[index + 1] - start;
        PackBitsDecoder.decodeRow(image.getCompositeData(), start, length, channelRow);
    }
}
