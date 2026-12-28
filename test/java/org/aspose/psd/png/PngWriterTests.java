package org.aspose.psd.png;

import org.aspose.psd.Image;
import org.aspose.psd.ImageOptions.PngOptions;
import org.aspose.psd.Rectangle;
import org.aspose.psd.coreexceptions.ImageSaveException;
import org.aspose.psd.coreexceptions.InvalidDataException;
import org.aspose.psd.helpers.PsdTestFixtureBase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.zip.Inflater;
import java.util.zip.InflaterInputStream;

import static org.junit.jupiter.api.Assertions.*;

public final class PngWriterTests extends PsdTestFixtureBase {

    @ParameterizedTest
    @ValueSource(strings = {"composite-raw.psd", "composite-rle.psb"})
    public void saveFullCanvasWritesRgbRowsInOneZlibStream(String fileName) throws IOException, ImageSaveException {
        try (Image image = Image.load(getTestDataPath(fileName))) {
            PngOptions png = new PngOptions();
            Path path = Path.of(_testDir, fileName + ".png");
            image.save(path.toString(), png);

            byte[] bytes = Files.readAllBytes(path);
            assertArrayEquals(new byte[]{(byte) 137, 80, 78, 71, 13, 10, 26, 10},
                    Arrays.copyOfRange(bytes, 0, 8));

            int[] offset = new int[]{8};
            assertArrayEquals(new byte[]{
                    0, 0, 0, 3, 0, 0, 0, 2, // Width and height
                    8, 2, 0, 0, 0           // RGB8, standard compression and filtering, no interlacing
            }, readChunk(bytes, offset, "IHDR"));

            ByteArrayOutputStream data = new ByteArrayOutputStream();
            int a = 0;
            while (offset[0] < bytes.length - 12) {

                data.write(readChunk(bytes, offset, "IDAT"));
                a++;
            }

            assertArrayEquals(new byte[0], readChunk(bytes, offset, "IEND"));
            assertEquals(bytes.length, offset[0]);

            byte[] zlib = data.toByteArray();
            assertEquals(0x78, zlib[0] & 0xFF);
            assertEquals(0, zlib[1] & 0x20, "A PNG cannot require a preset dictionary.");
            assertEquals(0, (((zlib[0] & 0xFF) << 8) | (zlib[1] & 0xFF)) % 31);
            // Reference Adler-32 of the two uncompressed rows below, including both filter bytes.
            int adler32 = ByteBuffer.wrap(zlib, zlib.length - 4, 4)
                    .order(ByteOrder.BIG_ENDIAN).getInt();
            assertEquals(0x505A08B2, adler32);

            Inflater rawInflater = new Inflater(true);
            try (ByteArrayInputStream compressed = new ByteArrayInputStream(zlib, 2, zlib.length - 6);
                 InflaterInputStream inflater = new InflaterInputStream(compressed, rawInflater);
                 ByteArrayOutputStream rows = new ByteArrayOutputStream()) {
                inflater.transferTo(rows);
                assertArrayEquals(new byte[]{
                        0, (byte) 255, 10, 20, 15, (byte) 250, 25, 30, 35, (byte) 245,
                        0, (byte) 240, (byte) 235, 40, (byte) 150, 45, (byte) 230, (byte) 225, 125, 50
                }, rows.toByteArray());
            } finally {
                rawInflater.end();
            }
        }
    }



    @Test
    public void saveRowLengthOverflowsRejectsAreaBeforeWriting() throws IOException {
        try (Image image = Image.load(getTestDataPath("composite-raw.psd"))) {
            PngOptions png = new PngOptions();
            ByteArrayOutputStream stream = new ByteArrayOutputStream();
            Path path = Path.of(getTestDataPath("overflow.png"));
            Rectangle area = new Rectangle(0, 0, Integer.MAX_VALUE, 1);

            assertThrows(RuntimeException.class, () -> image.save(path.toString(), png, area));
            assertThrows(RuntimeException.class, () -> image.save(stream, png, area));
            assertFalse(Files.exists(path));
            assertEquals(0, stream.size());
        }
    }

    private static byte[] readChunk(byte[] bytes, int[] offsetRef, String type) {
        int offset = offsetRef[0];
        int length = ((bytes[offset] & 0xFF) << 24)
                | ((bytes[offset + 1] & 0xFF) << 16)
                | ((bytes[offset + 2] & 0xFF) << 8)
                | (bytes[offset + 3] & 0xFF);
        assertTrue(length >= 0 && length <= bytes.length - offset - 12);
        assertEquals(type, new String(bytes, offset + 4, 4, StandardCharsets.US_ASCII));

        int crc = 0xFFFFFFFF;
        for (int i = offset + 4, end = offset + 8 + length; i < end; i++) {
            crc ^= (bytes[i] & 0xFF);
            for (int bit = 0; bit < 8; bit++) {
                crc = (crc >>> 1) ^ ((crc & 1) == 1 ? 0xEDB88320 : 0);
            }
        }

        int actualCrc = ((bytes[offset + 8 + length] & 0xFF) << 24)
                | ((bytes[offset + 9 + length] & 0xFF) << 16)
                | ((bytes[offset + 10 + length] & 0xFF) << 8)
                | (bytes[offset + 11 + length] & 0xFF);
        assertEquals(~crc, actualCrc, type);

        byte[] payload = Arrays.copyOfRange(bytes, offset + 8, offset + 8 + length);
        offsetRef[0] += 12 + length;
        return payload;
    }

}
