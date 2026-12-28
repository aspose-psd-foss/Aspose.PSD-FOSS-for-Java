package org.aspose.psd.composite;

import org.aspose.psd.*;
import org.aspose.psd.ImageOptions.PngOptions;
import org.aspose.psd.coreexceptions.InvalidDataException;
import org.aspose.psd.coreexceptions.PsdLoadException;
import org.aspose.psd.helpers.PsdTestFixtureBase;
import org.aspose.psd.sections.PsdHeader;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.Arguments;

import java.awt.Rectangle;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

public final class RleCompositeTests extends PsdTestFixtureBase {

    @ParameterizedTest
    @ValueSource(strings = {"composite-rle.psd", "composite-rle.psb"})
    public void readRow_MatchesExpectedPixelsAndPreservesDocument(String fileName) throws IOException, PsdLoadException {
        byte[] document = Files.readAllBytes(Paths.get(getTestDataPath(fileName)));

        try (ByteArrayInputStream source = new ByteArrayInputStream(document);
             PsdImage image = (PsdImage) Image.load(source)) {

            RleCompositeReader reader = new RleCompositeReader(image);
            byte[] row = new byte[image.getWidth() * 3];

            for (int y = image.getHeight() - 1; y >= 0; y--) {
                reader.readRow(y, row);
                for (int x = 0; x < image.getWidth(); x++) {
                    byte[] actualPixel = new byte[]{ row[3 * x], row[3 * x + 1], row[3 * x + 2] };
                    byte[] expectedPixel = new byte[] {
                            CompositeFixtureTests.EXPECTED_PIXELS[y][x].r,
                            CompositeFixtureTests.EXPECTED_PIXELS[y][x].g,
                            CompositeFixtureTests.EXPECTED_PIXELS[y][x].b };

                    final int finalX = x;
                    final int finalY = y;
                    assertArrayEquals(expectedPixel, actualPixel, () -> String.format("Pixel (%d, %d)", finalX, finalY));
                }
            }

            try (ByteArrayOutputStream saved = new ByteArrayOutputStream()) {
                image.save(saved);
                assertArrayEquals(document, saved.toByteArray());
            }
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {PsdHeader.PSD_VERSION, PsdHeader.PSB_VERSION})
    public void readRow_MixedPackets_DecodesAllChannels(int version) throws IOException {
        final int width = 1 + 128 + 2 + 128;
        List<Byte> packets = new ArrayList<>();
        long[] counts = new long[3];
        byte[] expected = new byte[3 * width];

        for (byte channel = 0; channel < 3; channel++) {
            int start = packets.size();
            Collections.addAll(packets, (byte) -128, (byte) 0, channel, (byte) -128, (byte) 127);

            for (int i = 0; i < 128; i++) {
                packets.add((byte) (i + Byte.toUnsignedInt(channel)));
            }

            Collections.addAll(packets, (byte) -1, (byte) (200 + Byte.toUnsignedInt(channel)), (byte) -127, (byte) (210 + Byte.toUnsignedInt(channel)), (byte) -128);

            counts[channel] = packets.size() - start;

            for (int x = 0; x < width; x++) {
                int sample;
                if (x == 0) {
                    sample = 0;
                } else if (x <= 128) {
                    sample = x - 1;
                } else if (x <= 130) {
                    sample = 200;
                } else {
                    sample = 210;
                }
                expected[3 * x + Byte.toUnsignedInt(channel)] = (byte) (sample + Byte.toUnsignedInt(channel));
            }
        }

        byte[] document = buildDocument((short) version, width, 1, counts, toByteArray(packets));

        try (InputStream source = new ByteArrayInputStream(document);
             PsdImage image = (PsdImage) Image.load(source)) {
            PngOptions png = new PngOptions();
            image.save(OutputStream.nullOutputStream(), png);

            byte[] row = new byte[expected.length];
            new RleCompositeReader(image).readRow(0, row);
            assertArrayEquals(expected, row);
        } catch (PsdLoadException e) {
            throw new RuntimeException(e);
        }
    }



    @Test
    public void readRow_PsbLargeCount_PreservesHighBits() throws IOException, PsdLoadException {
        byte[] data = new byte[65536 + 4];
        Arrays.fill(data, 0, 65534, (byte) 128);
        byte[] tail = {0, 11, 0, 22, 0, 33};
        System.arraycopy(tail, 0, data, 65534, tail.length);

        try (InputStream source = new ByteArrayInputStream(buildDocument(PsdHeader.PSB_VERSION, 1, 1,
                new long[]{65536, 2, 2}, data));
             PsdImage image = (PsdImage) Image.load(source)) {

            byte[] row = new byte[3];
            new RleCompositeReader(image).readRow(0, row);
            assertArrayEquals(new byte[]{11, 22, 33}, row);
        }
    }

    @Test
    public void readRow_WidePsb_DecodesAllLiteralPackets() throws IOException {
        final int width = 65536;
        final int rowLength = width + width / 128;
        byte[] data = new byte[3 * rowLength];
        for (int offset = 0; offset < data.length; offset += 129) {
            data[offset] = 127;
            for (int i = 0; i < 128; i++) {
                data[offset + 1 + i] = (byte) i;
            }
        }
        long[] counts = {rowLength, rowLength, rowLength};

        try (InputStream source = new ByteArrayInputStream(buildDocument(PsdHeader.PSB_VERSION, width, 1,
                counts, data));
             PsdImage image = (PsdImage) Image.load(source)) {

            byte[] row = new byte[3 * width];
            new RleCompositeReader(image).readRow(0, row);
            byte[] expected = new byte[row.length];
            for (int x = 0; x < width; x++) {
                Arrays.fill(expected, 3 * x, 3 * x + 3, (byte) (x % 128));
            }
            assertArrayEquals(expected, row);
        } catch (PsdLoadException e) {
            throw new RuntimeException(e);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"composite-rle.psd", "composite-rle.psb"})
    public void readRow_InvalidArguments_LeaveBufferUnchanged(String fileName) throws IOException {
        try (PsdImage image = (PsdImage) Image.load(getTestDataPath(fileName))) {
            RleCompositeReader reader = new RleCompositeReader(image);
            byte[] row = new byte[image.getWidth() * 3];

            assertThrows(IndexOutOfBoundsException.class, () -> reader.readRow(-1, row));
            assertThrows(IndexOutOfBoundsException.class, () -> reader.readRow(image.getHeight(), row));
            assertThrows(IllegalArgumentException.class, () -> reader.readRow(0, Arrays.copyOfRange(row, 1, row.length)));
            assertArrayEquals(new byte[row.length], row);
        }
    }


    @ParameterizedTest
    @ValueSource(ints = {PsdHeader.PSD_VERSION, PsdHeader.PSB_VERSION})
    public void load_TruncatedTable_ThrowsPsdLoadException(int version) throws IOException {
        byte[] document = buildDocument((short) version, 3, 1, new long[]{2, 2, 2}, new byte[0]);
        try (InputStream source = new ByteArrayInputStream(document, 0, document.length - 1)) {
            assertThrows(PsdLoadException.class, () -> Image.load(source));
        }
    }

    private static Stream<Arguments> invalidDocuments() throws IOException {
        List<Arguments> args = new ArrayList<>();
        for (short version : new short[]{PsdHeader.PSD_VERSION, PsdHeader.PSB_VERSION}) {
            String format = version == PsdHeader.PSD_VERSION ? "PSD" : "PSB";
            byte[] valid = {(byte) 254, 11, (byte) 254, 22, (byte) 254, 33};
            Object[][] cases = {
                    {"MissingByte", new long[]{2, 2, 2}, Arrays.copyOfRange(valid, 0, 5)},
                    {"ExtraByte", new long[]{2, 2, 2}, concatenate(valid, (byte) 128)},
                    {"ShiftedBoundary", new long[]{1, 3, 2}, valid},
                    {"EmptyRow", new long[]{0, 2, 2}, new byte[]{(byte) 254, 22, (byte) 254, 33}},
                    {"TruncatedLiteral", new long[]{3, 2, 2}, new byte[]{2, 1, 2, (byte) 254, 22, (byte) 254, 33}},
                    {"TruncatedRepeat", new long[]{1, 2, 2}, new byte[]{(byte) 254, (byte) 254, 22, (byte) 254, 33}},
                    {"ShortRow", new long[]{2, 2, 2}, new byte[]{(byte) 255, 11, (byte) 254, 22, (byte) 254, 33}},
                    {"LongRepeat", new long[]{2, 2, 2}, new byte[]{(byte) 253, 11, (byte) 254, 22, (byte) 254, 33}},
                    {"LongLiteral", new long[]{5, 2, 2}, new byte[]{3, 1, 2, 3, 4, (byte) 254, 22, (byte) 254, 33}},
                    {"PacketAfterWidth", new long[]{4, 2, 2}, new byte[]{(byte) 254, 11, 0, 7, (byte) 254, 22, (byte) 254, 33}},
                    {"OutsideCrop", new long[]{2, 2, 2, 2, 2, 2},
                            new byte[]{(byte) 254, 1, (byte) 254, 2, (byte) 254, 3, (byte) 254, 4,
                                    (byte) 254, 5, (byte) 255, 6}}
            };
            for (Object[] item : cases) {
                String name = (String) item[0];
                long[] counts = (long[]) item[1];
                byte[] data = (byte[]) item[2];
                byte[] document = buildDocument(version, 3, (int) (counts.length / 3), counts, data);
                args.add(Arguments.of(document, "Save_InvalidRle_" + format + "_" + name));
            }
        }
        byte[] oversized = buildDocument(PsdHeader.PSB_VERSION, 3, 1, new long[]{0x80000000L, 2, 2}, new byte[4]);
        args.add(Arguments.of(oversized, "Save_InvalidRle_PSB_CountAboveInt32"));
        return args.stream();
    }

    @ParameterizedTest
    @MethodSource("invalidDocuments")
    public void save_InvalidRle_RejectsBeforeWriting(byte[] document) throws IOException, PsdLoadException {
        try (InputStream source = new ByteArrayInputStream(document);
             PsdImage image = (PsdImage) Image.load(source)) {

            PngOptions png = new PngOptions();
            Path path = Path.of(_testDir, java.util.UUID.randomUUID().toString());
            byte[] expected = {1, 2, 3};
            Files.write(path, expected);

            ByteArrayOutputStream destination = new ByteArrayOutputStream();
            destination.write(expected);
            destination.flush();
            byte[] before = destination.toByteArray();

            assertThrows(RuntimeException.class, () -> image.save(path.toString(), png));
            assertThrows(RuntimeException.class, () -> image.save(destination, png, new org.aspose.psd.Rectangle(0, 0, 1, 1)));

            assertArrayEquals(expected, Files.readAllBytes(path));
            assertArrayEquals(before, destination.toByteArray());

            try (ByteArrayOutputStream saved = new ByteArrayOutputStream()) {
                image.save(saved);
                assertArrayEquals(document, saved.toByteArray());
            }
        }
    }

    private static byte[] buildDocument(short version, int width, int height, long[] counts, byte[] data) throws IOException {
        try (ByteArrayOutputStream stream = new ByteArrayOutputStream();
             BigEndianWriter writer = new BigEndianWriter(stream, true)) {

            writer.write(buildHeaderBytes(version, 3, width, height));
            writer.writeInt(0); // Color mode data
            writer.writeInt(0); // Image resources
            if (version == PsdHeader.PSB_VERSION) {
                writer.writeLong(0L);
            } else {
                writer.writeInt(0);
            }

            writer.writeShort((short) CompressionMethod.RLE.getValue());
            for (long count : counts) {
                if (version == PsdHeader.PSB_VERSION) {
                    writer.writeInt(toCheckedUInt32(count));
                } else {
                    writer.writeShort(toCheckedUInt16(count));
                }
            }

            writer.write(data);
            return stream.toByteArray();
        }
    }

    private static int toCheckedUInt32(long value) {
        if (value < 0 || value > 0xFFFFFFFFL) {
            throw new ArithmeticException("Value out of range for uint: " + value);
        }
        return (int) value;
    }

    private static short toCheckedUInt16(long value) {
        if (value < 0 || value > 0xFFFFL) {
            throw new ArithmeticException("Value out of range for ushort: " + value);
        }
        return (short) value;
    }

    private static byte[] toByteArray(List<Byte> list) {
        byte[] arr = new byte[list.size()];
        for (int i = 0; i < list.size(); i++) {
            arr[i] = list.get(i);
        }
        return arr;
    }

    private static byte[] concatenate(byte[] a, byte b) {
        byte[] result = Arrays.copyOf(a, a.length + 1);
        result[a.length] = b;
        return result;
    }
}
