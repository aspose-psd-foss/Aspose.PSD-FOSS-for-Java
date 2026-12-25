package org.aspose.psd;

import java.io.IOException;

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
        int srcIdx = 0;
        int dstIdx = 0;

        while (srcIdx < source.length) {
            int control = source[srcIdx++] & 0xFF;
            if (control == 128) {
                continue; // No-op, also valid after the last pixel.
            }

            boolean literal = control < 128;
            int count = literal ? control + 1 : 257 - control;
            int inputLength = literal ? count : 1;

            if (srcIdx + inputLength - 1 >= source.length) {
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
                for (int i = 0; i < count; i++) {
                    destination[dstIdx + i] = value;
                }
                srcIdx += 1;
            }

            dstIdx += count;
        }

        if (dstIdx != destination.length) {
            throw new IOException("The decoded PackBits row is shorter than the image width.");
        }
    }
}
