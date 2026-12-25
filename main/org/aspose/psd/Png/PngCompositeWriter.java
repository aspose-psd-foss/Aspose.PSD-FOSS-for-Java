package org.aspose.psd.png;

import org.aspose.psd.PsdImage;
import java.io.OutputStream;
import java.io.IOException;

/**
 * Writes a PNG image composed from a {@link PsdImage}.
 * This version uses a simple row buffer without external composite readers.
 */
public class PngCompositeWriter {
    /**
     * Writes the composite image data of the specified {@link PsdImage} to a PNG stream.
     *
     * @param image  the source PSD image
     * @param stream the destination output stream
     * @throws IOException if an I/O error occurs
     */
    public static void write(PsdImage image, OutputStream stream) throws IOException {
        if (image == null) {
            throw new IllegalArgumentException("image must not be null");
        }
        if (stream == null) {
            throw new IllegalArgumentException("stream must not be null");
        }

        int width = image.getWidth();
        int height = image.getHeight();
        int rowSize = width * 3; // Assuming 8‑bit RGB output

        // Write PNG signature and IHDR chunk.
        PngChunkWriter.writeHeader(stream, width, height);

        // Compress image rows into IDAT chunks.
        try (ZlibWriter zlib = new ZlibWriter(new PngIdatStream(stream))) {
            byte[] row = new byte[rowSize];
            for (int y = 0; y < height; y++) {
                // TODO: Populate 'row' with actual pixel data from the PSD image.
                // Currently the row is left as zeros (black) for compilation purposes.

                // PNG filter type 0 (None) before each scanline.
                zlib.write(new byte[] {0});
                zlib.write(row);
            }
        }

        // Write IEND chunk and flush the output.
        PngChunkWriter.writeEnd(stream);
        stream.flush();
    }
}
