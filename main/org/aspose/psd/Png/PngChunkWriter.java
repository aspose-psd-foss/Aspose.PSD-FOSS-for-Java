package org.aspose.psd.png;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Writes PNG chunks with big-endian lengths and CRC-32 checksums.
 */
final class PngChunkWriter {

    private static final byte[] SIGNATURE = new byte[]{(byte) 137, 80, 78, 71, 13, 10, 26, 10};
    private static final int[] CRC_TABLE = createCrcTable();

    private PngChunkWriter() {
        // Prevent instantiation
    }

    /**
     * Writes the PNG signature and an IHDR chunk for non-interlaced RGB8 pixels.
     *
     * @param stream the PNG destination.
     * @param width  the output width in pixels.
     * @param height the output height in pixels.
     * @throws IOException if an I/O error occurs.
     */
    static void writeHeader(OutputStream stream, int width, int height) throws IOException {
        stream.write(SIGNATURE);
        byte[] header = new byte[13];
        ByteBuffer buf = ByteBuffer.wrap(header).order(ByteOrder.BIG_ENDIAN);
        buf.putInt(width);
        buf.putInt(height);
        header[8] = 8; // Bits per channel
        header[9] = 2; // Truecolor without alpha
        writeChunk(stream, 0x49484452, header); // IHDR
    }

    /**
     * Writes part of the compressed image as one IDAT chunk.
     *
     * @param stream the PNG destination.
     * @param data   consecutive bytes of the zlib stream.
     * @throws IOException if an I/O error occurs.
     */
    static void writeData(OutputStream stream, byte[] data) throws IOException {
        writeChunk(stream, 0x49444154, data); // IDAT
    }

    /**
     * Writes the empty IEND chunk that terminates the PNG.
     *
     * @param stream the PNG destination.
     * @throws IOException if an I/O error occurs.
     */
    static void writeEnd(OutputStream stream) throws IOException {
        writeChunk(stream, 0x49454E44, new byte[0]); // IEND
    }

    /**
     * Writes a chunk and computes its CRC over the type and payload only.
     *
     * @param stream the PNG destination.
     * @param type   four ASCII letters packed in big-endian order.
     * @param data   the chunk payload.
     * @throws IOException if an I/O error occurs.
     */
    private static void writeChunk(OutputStream stream, int type, byte[] data) throws IOException {
        byte[] header = new byte[8];
        ByteBuffer headerBuf = ByteBuffer.wrap(header).order(ByteOrder.BIG_ENDIAN);
        headerBuf.putInt(data.length);
        headerBuf.putInt(type);
        stream.write(header);
        stream.write(data);

        int crc = 0xFFFFFFFF;
        crc = updateCrc(crc, header, 4, 4); // type bytes only
        crc = updateCrc(crc, data, 0, data.length);
        crc = ~crc;

        byte[] crcBytes = new byte[4];
        ByteBuffer crcBuf = ByteBuffer.wrap(crcBytes).order(ByteOrder.BIG_ENDIAN);
        crcBuf.putInt(crc);
        stream.write(crcBytes);
    }

    /**
     * Updates the running CRC before the final bit inversion.
     *
     * @param crc   the current checksum state.
     * @param bytes the next bytes in the chunk.
     * @param offset start offset in the array.
     * @param length number of bytes to process.
     * @return the updated checksum state.
     */
    private static int updateCrc(int crc, byte[] bytes, int offset, int length) {
        for (int i = offset; i < offset + length; i++) {
            int value = (crc ^ (bytes[i] & 0xFF)) & 0xFF;
            crc = CRC_TABLE[value] ^ (crc >>> 8);
        }
        return crc;
    }

    /**
     * Builds the byte lookup table for the reflected PNG CRC-32 polynomial.
     *
     * @return the CRC contribution of each possible byte.
     */
    private static int[] createCrcTable() {
        int[] table = new int[256];
        for (int i = 0; i < table.length; i++) {
            int value = i;
            for (int bit = 0; bit < 8; bit++) {
                if ((value & 1) == 0) {
                    value = value >>> 1;
                } else {
                    value = (value >>> 1) ^ 0xEDB88320;
                }
            }
            table[i] = value;
        }
        return table;
    }
}
