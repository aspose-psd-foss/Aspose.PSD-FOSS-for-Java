package org.aspose.psd;

import java.io.IOException;
import java.util.Arrays;
import java.util.Objects;

public final class PackBitsDecoder {
    private PackBitsDecoder() {
    }

    /**
     * Decodes PackBits packets within a single PSD or PSB channel row.
     *
     * @param source      The bytes assigned to this row by the RLE length table.
     * @param destination One byte per pixel in the uncompressed row.
     * @throws IOException If the PackBits packet is malformed or exceeds expected lengths.
     */
    public static void decodeRow(byte[] source, byte[] destination) throws IOException {
        Objects.requireNonNull(source, "source");
        decodeRow(source, 0, source.length, destination);
    }

    /**
     * Decodes PackBits packets within a slice of a byte array for a single PSD or PSB channel row.
     *
     * @param source      The buffer containing compressed RLE data.
     * @param start       The starting index in {@code source}.
     * @param length      The number of compressed bytes assigned to this row.
     * @param destination One byte per pixel in the uncompressed row.
     * @throws IOException If the PackBits packet is malformed or exceeds expected lengths.
     */
    public static void decodeRow(byte[] source, int start, int length, byte[] destination) throws IOException {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(destination, "destination");
        if (start < 0 || length < 0 || start > source.length - length) {
            throw new IndexOutOfBoundsException("Invalid slice range: start=" + start + ", length=" + length);
        }

        int srcIdx = start;
        int endIdx = start + length;
        int dstIdx = 0;

        while (srcIdx < endIdx) {
            int control = source[srcIdx++] & 0xFF;
            if (control == 128) {
                continue; // No-op, also valid after the last pixel.
            }

            boolean literal = control < 128;
            int count = literal ? control + 1 : 257 - control;
            int inputLength = literal ? count : 1;

            if (srcIdx + inputLength - 1 >= endIdx) {
                throw new IOException("A PackBits packet extends beyond the compressed row.");
            }

            if (dstIdx + count > destination.length) {
                throw new IOException("A PackBits packet exceeds the image width.");
            }

            if (literal) {
                System.arraycopy(source, srcIdx, destination, dstIdx, count);
                srcIdx += count;
            } else {
                byte value = source[srcIdx];
                Arrays.fill(destination, dstIdx, dstIdx + count, value);
                srcIdx += 1;
            }

            dstIdx += count;
        }

        if (dstIdx != destination.length) {
            throw new IOException("The decoded PackBits row is shorter than the image width.");
        }
    }
}
