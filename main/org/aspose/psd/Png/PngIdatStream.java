package org.aspose.psd.png;

import java.io.IOException;
import java.io.OutputStream;
import java.util.Arrays;

/**
 * Wraps each write from the compressor in an IDAT chunk without buffering the complete PNG.
 * The caller owns the destination stream.
 */
final class PngIdatStream extends OutputStream {
    private final OutputStream destination;

    /**
     * Creates a write-only adapter for the image data portion of a PNG.
     *
     * @param destination The stream positioned after the PNG header.
     */
    PngIdatStream(OutputStream destination) {
        this.destination = destination;
    }

    /**
     * Writes the specified byte range as an IDAT chunk.
     *
     * @param buffer the compressed bytes.
     * @param offset the first byte to write.
     * @param count  the number of bytes to write.
     */
    @Override
    public void write(byte[] buffer, int offset, int count) throws IOException {
        if (count == 0) {
            return;
        }
        write(Arrays.copyOfRange(buffer, offset, offset + count));
    }

    /**
     * Writes a block of the zlib stream as an IDAT chunk.
     *
     * @param buffer the bytes to write.
     */
    @Override
    public void write(byte[] buffer) throws IOException {
        if (buffer.length == 0) {
            return;
        }
        PngChunkWriter.writeData(destination, buffer);
    }

    /**
     * Flushes the caller's destination stream.
     */
    @Override
    public void flush() throws IOException {
        destination.flush();
    }

    /**
     * Writes a single byte wrapped in an IDAT chunk.
     *
     * @param b the byte to write.
     */
    @Override
    public void write(int b) throws IOException {
        write(new byte[]{(byte) b});
    }
}
