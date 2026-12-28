package org.aspose.psd.composite;

import org.aspose.psd.Image;
import org.aspose.psd.ImageOptions.PngOptions;
import org.aspose.psd.PsdImage;
import org.aspose.psd.RawCompositeReader;
import org.aspose.psd.Rectangle;
import org.aspose.psd.coreexceptions.InvalidDataException;
import org.aspose.psd.coreexceptions.PsdLoadException;
import org.aspose.psd.helpers.PsdTestFixtureBase;
import org.aspose.psd.sections.PsdHeader;
import org.aspose.psd.CompressionMethod;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.UUID;

public final class RawCompositeTests extends PsdTestFixtureBase {

    @ParameterizedTest
    @CsvSource({
            "'composite-raw.psd',0",
            "'composite-raw.psd',1",
            "'composite-raw.psd',6",
            "'composite-raw.psb',0",
            "'composite-raw.psb',1",
            "'composite-raw.psb',6"
    })
    public void ReadRow_MatchesExpectedPixelsAndPreservesDocument(String fileName, int trailingLength) throws IOException {
        byte[] document = Files.readAllBytes(Paths.get(getTestDataPath(fileName)));
        int originalLength = document.length;
        document = Arrays.copyOf(document, originalLength + trailingLength);
        Arrays.fill(document, originalLength, document.length, (byte) 0xAB);

        try (ByteArrayInputStream source = new ByteArrayInputStream(document);
             PsdImage image = (PsdImage) Image.load(source)) {

            PngOptions png = new PngOptions();
            image.save(OutputStream.nullOutputStream(), png);

            byte[] row = new byte[image.getWidth() * 3];

            for (int y = image.getHeight() - 1; y >= 0; y--) {
                RawCompositeReader.readRow(image, y, row);
                for (int x = 0; x < image.getWidth(); x++) {
                    int r = row[3 * x] & 0xFF;
                    int g = row[3 * x + 1] & 0xFF;
                    int b = row[3 * x + 2] & 0xFF;
                    CompositeFixtureTests.Pixel expected = CompositeFixtureTests.EXPECTED_PIXELS[y][x];
                    final int finalX = x;
                    final int finalY = y;
                    Assertions.assertEquals(
                            expected,
                            new CompositeFixtureTests.Pixel((byte) r, (byte) g, (byte) b),
                            () -> String.format("Pixel (%d, %d)", finalX, finalY));
                }
            }


            try (ByteArrayOutputStream saved = new ByteArrayOutputStream()) {
                image.save(saved);
                Assertions.assertArrayEquals(document, saved.toByteArray());
            }
        } catch (PsdLoadException e) {
            throw new RuntimeException(e);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"composite-raw.psd", "composite-raw.psb"})
    public void ReadRow_InvalidArguments_LeaveBufferUnchanged(String fileName) throws IOException {
        try (PsdImage image = (PsdImage) Image.load(getTestDataPath(fileName))) {
            byte[] row = new byte[image.getWidth() * 3];

            Assertions.assertThrows(IndexOutOfBoundsException.class,
                    () -> RawCompositeReader.readRow(image, -1, row));
            Assertions.assertThrows(IndexOutOfBoundsException.class,
                    () -> RawCompositeReader.readRow(image, image.getHeight(), row));
            Assertions.assertThrows(IllegalArgumentException.class,
                    () -> RawCompositeReader.readRow(image, 0, Arrays.copyOfRange(row, 0, row.length - 1)));

            for (byte b : row) {
                Assertions.assertEquals(0, b);
            }
        }
    }

    @ParameterizedTest
    @CsvSource({
            PsdHeader.PSD_VERSION + ",3,2,17",
            PsdHeader.PSB_VERSION + ",3,2,17",
            PsdHeader.PSD_VERSION + ",30000,30000,3",
            PsdHeader.PSB_VERSION + ",300000,300000,3",
            PsdHeader.PSB_VERSION + ",15860,270805,12"
    })
    public void Save_InvalidRawLength_RejectsBeforeWriting(int version, int width, int height, int length) throws IOException {
        byte[] document = BuildRawDocument((short) version, width, height, length);
        try (ByteArrayInputStream source = new ByteArrayInputStream(document);
             Image image = Image.load(source)) {

            PngOptions png = new PngOptions();
            File tempFile = new File(_testDir, UUID.randomUUID().toString());
            Rectangle area = new Rectangle(0, 0, 1, 1);
            ByteArrayOutputStream destination = new ByteArrayOutputStream();

            Assertions.assertThrows(InvalidDataException.class,
                    () -> image.save(tempFile.getAbsolutePath(), png));
            Assertions.assertThrows(InvalidDataException.class,
                    () -> image.save(destination, png, area));

            Assertions.assertFalse(tempFile.exists());
            Assertions.assertEquals(0, destination.size());

            try (ByteArrayOutputStream saved = new ByteArrayOutputStream()) {
                image.save(saved);
                Assertions.assertArrayEquals(document, saved.toByteArray());
            }
        } catch (PsdLoadException e) {
            throw new RuntimeException(e);
        }
    }

    private static byte[] BuildRawDocument(short version, int width, int height, int length) throws IOException {
        try (ByteArrayOutputStream stream = new ByteArrayOutputStream()) {
            stream.write(BuildHeaderBytes(version, width, height));
            stream.write(new byte[8]); // Empty color mode data and image resources.
            stream.write(new byte[version == PsdHeader.PSB_VERSION ? 8 : 4]); // Layer and mask section length.
            stream.write(BuildImageDataSection(CompressionMethod.Raw, new byte[length]));
            return stream.toByteArray();
        }
    }

    // Placeholder methods assumed to exist elsewhere in the test suite.
    private static byte[] BuildHeaderBytes(short version, int width, int height) {
        // Implementation provided in other test utilities.
        return new byte[0];
    }

    private static byte[] BuildImageDataSection(CompressionMethod compression, byte[] data) {
        // Implementation provided in other test utilities.
        return new byte[0];
    }
}
