package org.aspose.psd.png;

import java.io.IOException;
import java.io.OutputStream;
import java.util.zip.Deflater;
import java.util.zip.DeflaterOutputStream;

/**
 * Adds the zlib header and Adler-32 trailer around a single raw Deflate stream.
 */
final class ZlibWriter implements AutoCloseable {
    private static final int MODULUS = 65521;
    private static final byte[] ZEROS = new byte[8192];
    private final OutputStream output;
    private final DeflaterOutputStream deflate;
    private int sum = 1;
    private int runningSum;
    private boolean disposed;

    /**
     * Starts a zlib stream using Deflate and a 32 KiB window without a preset dictionary.
     *
     * @param output The destination, which remains open after the trailer is written.
     * @throws IOException if an I/O error occurs.
     */
    ZlibWriter(OutputStream output) throws IOException {
        this.output = output;
        // Write zlib header (CMF=0x78, FLG=0x9C for default compression)
        output.write(new byte[]{(byte) 0x78, (byte) 0x9C});
        Deflater deflater = new Deflater(Deflater.DEFAULT_COMPRESSION, true); // raw deflate
        this.deflate = new DeflaterOutputStream(output, deflater, true);
    }

    /**
     * Compresses the input and includes each uncompressed byte in the Adler-32 checksum.
     *
     * @param bytes  the next bytes of the uncompressed image.
     * @throws IOException if an I/O error occurs.
     */
    public void write(byte[] bytes) throws IOException {
        write(bytes, 0, bytes.length);
    }

    /**
     * Compresses the input and includes each uncompressed byte in the Adler-32 checksum.
     *
     * @param bytes  the source array.
     * @param offset start offset in the array.
     * @param length number of bytes to write.
     * @throws IOException if an I/O error occurs.
     */
    public void write(byte[] bytes, int offset, int length) throws IOException {
        // Write raw deflate data first
        deflate.write(bytes, offset, length);

        int remaining = length;
        int pos = offset;
        while (remaining > 0) {
            int count = Math.min(5552, remaining);
            for (int i = 0; i < count; i++) {
                int value = bytes[pos + i] & 0xFF;
                sum = (sum + value) % MODULUS;
                runningSum = (runningSum + sum) % MODULUS;
            }
            pos += count;
            remaining -= count;
        }
    }

    /**
     * Compresses zero bytes for the filter and black pixels in fixed-size blocks.
     * Updates Adler-32 for the entire run without visiting each zero individually.
     *
     * @param count the number of zero bytes to compress.
     * @throws IOException if an I/O error occurs.
     */
    public void writeZeros(int count) throws IOException {
        // Each zero adds the unchanged first sum to the second sum.
        long temp = ((long) runningSum + ((long) sum * count));
        runningSum = (int) (temp % MODULUS);

        while (count > 0) {
            int length = Math.min(count, ZEROS.length);
            deflate.write(ZEROS, 0, length);
            count -= length;
        }
    }

    /**
     * Finishes Deflate before appending the big-endian checksum of all uncompressed bytes.
     *
     * @throws IOException if an I/O error occurs.
     */
    @Override
    public void close() throws IOException {
        if (disposed) {
            return;
        }
        disposed = true;
        deflate.finish();
        deflate.close();

        int checksum = (runningSum << 16) | sum;
        output.write((checksum >>> 24) & 0xFF);
        output.write((checksum >>> 16) & 0xFF);
        output.write((checksum >>> 8) & 0xFF);
        output.write(checksum & 0xFF);
    }
}
