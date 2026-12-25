package org.aspose.psd.png;

import org.aspose.psd.*;

import java.io.IOException;
import java.io.OutputStream;

/**
 * Exports a rectangular area of the saved RGB8 composite without rendering layers.
 */
public final class PngCompositeWriter {
    private final PsdImage image;
    private final RleCompositeReader rle;
    private final Rectangle area;
    private final byte[] row;

    /**
     * Checks the PNG row length, validates the entire saved composite and allocates
     * a reusable buffer for one source row. No output is written during these checks.
     *
     * @param image The PSD or PSB containing the saved composite.
     * @param area  The requested area with positive dimensions.
     */
    public PngCompositeWriter(PsdImage image, Rectangle area) throws IOException {
        if ((long) area.getWidth() * 3 + 1 > Integer.MAX_VALUE) {
            throw new IOException("The PNG scanline size exceeds the supported range.");
        }

        this.image = image;
        this.area = area;
        this.rle = PsdCompositeValidator.validate(image);
        this.row = new byte[image.getWidth() * 3];
    }

    /**
     * Writes the PNG at the current position. Pixels outside the canvas are black.
     *
     * @param destination The writable stream, which remains open.
     */
    public void write(OutputStream destination) throws IOException {
        PngChunkWriter.writeHeader(destination, area.getWidth(), area.getHeight());
        try (PngIdatStream chunks = new PngIdatStream(destination);
             ZlibWriter data = new ZlibWriter(chunks)) {
            writeRows(data);
        }

        PngChunkWriter.writeEnd(destination);
    }

    /**
     * Copies only the part of each output row that overlaps the canvas.
     * Rows entirely outside the canvas are filled with black without reading the source.
     * The first zero byte of every scanline selects PNG filter type 0.
     *
     * @param data The single zlib stream shared by all PNG rows.
     */
    private void writeRows(ZlibWriter data) throws IOException {
        long left = Math.max(0L, area.getX());
        long right = Math.min(image.getWidth(), (long) area.getX() + area.getWidth());
        int rowLength = 1 + 3 * area.getWidth();

        for (int y = 0; y < area.getHeight(); y++) {
            long sourceY = (long) area.getY() + y;
            if (right <= left || sourceY < 0 || sourceY >= image.getHeight()) {
                data.writeZeros(rowLength);
                continue;
            }

            if (rle == null) {
                RawCompositeReader.readRow(image, (int) sourceY, row);
            } else {
                rle.readRow((int) sourceY, row);
            }

            int prefix = 1 + 3 * (int) (left - area.getX());
            int length = 3 * (int) (right - left);
            data.writeZeros(prefix);
            data.write(row, 3 * (int) left, length);
            data.writeZeros(rowLength - prefix - length);
        }
    }
}
