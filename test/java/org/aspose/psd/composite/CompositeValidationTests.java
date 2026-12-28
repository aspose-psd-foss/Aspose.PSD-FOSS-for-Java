package org.aspose.psd.composite;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.UUID;

import org.aspose.psd.*;
import org.aspose.psd.ImageOptions.PngOptions;
import org.aspose.psd.coreexceptions.InvalidDataException;
import org.aspose.psd.coreexceptions.InvalidOperationException;
import org.aspose.psd.coreexceptions.NotSupportedException;
import org.aspose.psd.coreexceptions.PsdLoadException;
import org.aspose.psd.helpers.PsdTestFixtureBase;
import org.aspose.psd.sections.PsdHeader;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

public final class CompositeValidationTests extends PsdTestFixtureBase {
    // The hdrt and hdra blocks from Color Mode Data of a 1x1 RGB32 PSD saved by Photoshop 2025.
    private static final String RGB32_COLOR_MODE_DATA_BASE64 =
            "aGRydAAAAAM+a4UfAAAAAgAAAAcATABpAG4AZQBhAHIAAAACAAIAAAAAAP8A/wEBAAAAAAAAAABBgAAA"
                    + "AAAAAQAAAAA/gAAAaGRyYQAAAAYAAAAAQaAAAEHwAAAAAAAAAAAAAD+AAAAAAAAAAAA=";

    @ParameterizedTest
    @ValueSource(strings = {
            "composite-raw.psd",
            "composite-rle.psd",
            "composite-raw.psb",
            "composite-rle.psb",
            "test.psd",
            "layered.psb"
    })
    public void saveSupportedCompositeWritesPng(String fileName) throws IOException {
        try (Image image = Image.load(getTestDataPath(fileName));
             PngOptions png = new PngOptions();
             ByteArrayOutputStream output = new ByteArrayOutputStream()) {

            image.save(output, png);
            byte[] result = output.toByteArray();
            Assertions.assertArrayEquals(new byte[]{(byte) 137, 80, 78, 71, 13, 10, 26, 10},
                    java.util.Arrays.copyOf(result, 8));
        }
    }

    @ParameterizedTest
    @ValueSource(shorts = {PsdHeader.PSD_VERSION, PsdHeader.PSB_VERSION})
    public void saveWithMergedDataFlagAcceptsComposite(short version) throws IOException, PsdLoadException {
        try (ByteArrayInputStream source = new ByteArrayInputStream(
                buildDocument(version, buildVersionInfo(true)));
             Image image = Image.load(source)) {

            PngOptions png = new PngOptions();
            PsdImage psdImage = (PsdImage) image;
            var resources = psdImage.getParsedResources();
            Assertions.assertEquals(1, resources.size());
            Assertions.assertEquals(1057, resources.get(0).getResourceId());
            Assertions.assertArrayEquals(new byte[]{
                    0, 0, 0, 1, 1, // Version and merged data flag
                    0, 0, 0, 0, 0, 0, 0, 0, // Empty Unicode names
                    0, 0, 0, 1 // File version
            }, resources.get(0).getData());

            Assertions.assertDoesNotThrow(() -> image.save(OutputStream.nullOutputStream(), png));
        }
    }

    @ParameterizedTest
    @ValueSource(shorts = {PsdHeader.PSD_VERSION, PsdHeader.PSB_VERSION})
    public void saveFalseMergedDataFlagRejectsComposite(short version) throws IOException {
        assertExportFails(InvalidOperationException.class,
                buildDocument(version, buildVersionInfo(false)), null);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 3, 4})
    public void saveTruncatedVersionInfoRejectsComposite(int length) throws IOException {
        byte[] vi = new byte[length];
        assertExportFails(InvalidDataException.class,
                buildDocument(PsdHeader.PSD_VERSION, vi), null);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    public void saveEmptyPayloadRejectsComposite(boolean includeFlag) throws IOException {
        byte[] info = includeFlag ? buildVersionInfo(true) : null;
        assertExportFails(InvalidDataException.class,
                buildDocument(PsdHeader.PSD_VERSION, info, new byte[0]), null);
    }

    @ParameterizedTest
    @CsvSource({
            "Grayscale,8,1,Grayscale",
            "Rgb,16,3,16",
            "Rgb,8,4,\"4 channels\"",
            "Rgb,8,2,\"2 channels\""
    })
    public void saveUnsupportedHeaderReportsReason(ColorModes mode, int depth, int channels, String reason)
            throws IOException {
        assertExportFails(NotSupportedException.class,
                buildDocument(PsdHeader.PSD_VERSION, null, null, mode, (short) depth, (short) channels, CompressionMethod.Raw), reason);
    }

    @ParameterizedTest
    @CsvSource({
            "PsdVersion,Lab,Rgb",
            "PsbVersion,Lab,Rgb",
            "PsdVersion,Rgb,Lab",
            "PsbVersion,Rgb,Lab"
    })
    public void saveChangedColorModeRejectsPngAndPreservesHeaderEdit(short version,
                                                                     ColorModes originalMode,
                                                                     ColorModes currentMode) throws IOException, PsdLoadException {
        try (ByteArrayInputStream source = new ByteArrayInputStream(
                buildDocument(version, null, null, originalMode));
             PsdImage image = (PsdImage) PsdImage.load(source)) {

            image.setColorMode(currentMode);
            assertExportFails(NotSupportedException.class, image, "Lab",
                    buildDocument(version, null, null, currentMode));
        }
    }

    @Test
    public void saveRgb32WithHdrDataReportsUnsupportedDepth() throws IOException {
        byte[] document = buildDocument(PsdHeader.PSD_VERSION, null, null, ColorModes.Rgb,
                (short) 32, (short) 3, CompressionMethod.Raw);
        try (ByteArrayInputStream source = new ByteArrayInputStream(document);
             Image image = Image.load(source)) {

            Assertions.assertArrayEquals(Base64.getDecoder().decode(RGB32_COLOR_MODE_DATA_BASE64),
                    ((PsdImage) image).getParsedColorData().getRawData());
            assertExportFails(NotSupportedException.class, document, "32");
        } catch (PsdLoadException e) {
            throw new RuntimeException(e);
        }
    }

    @ParameterizedTest
    @EnumSource(CompressionMethod.class)
    public void saveZipCompositeReportsCompression(CompressionMethod compression) throws IOException {
        byte[] doc = CompositeFixtureTests.buildZipComposite(compression);
        assertExportFails(NotSupportedException.class, doc, compression.name());
    }

    @Test
    public void saveUnknownCompressionReportsStoredCode() throws IOException {
        assertExportFails(NotSupportedException.class,
                buildDocument(PsdHeader.PSD_VERSION, null, null, ColorModes.Rgb,
                        (short) 8, (short) 3, CompressionMethod.fromValue((short)42)),
                "42");
    }

    private <T extends Exception> void assertExportFails(Class<T> exceptionClass, byte[] document, String reason)
            throws IOException {
        try (ByteArrayInputStream source = new ByteArrayInputStream(document);
             Image image = Image.load(source)) {
            assertExportFails(exceptionClass, image, reason, document);
        } catch (PsdLoadException e) {
            throw new RuntimeException(e);
        }
    }

    private <T extends Exception> void assertExportFails(Class<T> exceptionClass, Image image, String reason,
                                                         byte[] expectedDocument) throws IOException {
        PngOptions png = new PngOptions();
        ByteArrayOutputStream destination = new ByteArrayOutputStream();
        destination.write(42);
        Path path = Path.of(_testDir, UUID.randomUUID().toString());

        T fileError = Assertions.assertThrows(exceptionClass,
                () -> image.save(path.toString(), png));
        T streamError = Assertions.assertThrows(exceptionClass,
                () -> {
                    if (image instanceof PsdImage) {
                        ((PsdImage) image).save(destination, png, image.getBounds());
                    } else {
                        image.save(destination, png);
                    }
                });

        if (reason != null) {
            Assertions.assertTrue(fileError.getMessage().contains(reason));
            Assertions.assertTrue(streamError.getMessage().contains(reason));
        }

        Assertions.assertFalse(Files.exists(path));
        Assertions.assertEquals(1, destination.size());
        Assertions.assertArrayEquals(new byte[]{42}, destination.toByteArray());

        ByteArrayOutputStream saved = new ByteArrayOutputStream();
        image.save(saved);
        Assertions.assertArrayEquals(expectedDocument, saved.toByteArray());
    }

    private static byte[] buildVersionInfo(boolean hasRealMergedData) throws IOException {
        try (ByteArrayOutputStream stream = new ByteArrayOutputStream();
             BigEndianWriter writer = new BigEndianWriter(stream, true)) {

            writer.writeInt(1); // Resource version
            writer.write((byte) (hasRealMergedData ? 1 : 0));
            writer.writeInt(0); // Writer name length in UTF-16 code units
            writer.writeInt(0); // Reader name length in UTF-16 code units
            writer.writeInt(1); // File version
            return stream.toByteArray();
        }
    }

    private static byte[] buildDocument(int version, byte[] versionInfo) throws IOException {
        return buildDocument(version, versionInfo, null, ColorModes.Rgb,
                (short) 8, (short) 3, CompressionMethod.Raw);
    }

    private static byte[] buildDocument(int version, byte[] versionInfo, byte[] payload) throws IOException {
        return buildDocument(version, versionInfo, payload, ColorModes.Rgb,
                (short) 8, (short) 3, CompressionMethod.Raw);
    }

    private static byte[] buildDocument(int version, byte[] versionInfo, byte[] payload, ColorModes mode)
            throws IOException {
        return buildDocument(version, versionInfo, payload, mode,
                (short) 8, (short) 3, CompressionMethod.Raw);
    }

    private static byte[] buildDocument(int version, byte[] versionInfo, byte[] payload,
                                        ColorModes mode, short depth, short channels,
                                        CompressionMethod compression) throws IOException {
        try (ByteArrayOutputStream stream = new ByteArrayOutputStream();
             BigEndianWriter writer = new BigEndianWriter(stream, true)) {

            writer.write(buildHeaderBytes(version, channels, depth, mode));
            byte[] colorData = (mode == ColorModes.Rgb && depth == 32)
                    ? Base64.getDecoder().decode(RGB32_COLOR_MODE_DATA_BASE64)
                    : new byte[0];
            writer.write(buildColorDataSection(colorData));
            byte[] resources = versionInfo == null ? new byte[0] : buildResourcesPayload(new int[]{1057}, versionInfo);
            writer.writeInt(resources.length);
            writer.write(resources);
            if (version == PsdHeader.PSB_VERSION) {
                writer.writeLong(0L);
            } else {
                writer.writeInt(0);
            }

            writer.write(buildImageDataSection(compression,
                    payload != null ? payload : new byte[channels * depth / 8]));
            return stream.toByteArray();
        }
    }

    // Placeholder methods for header, color data, resources, and image data building.
    // In the real implementation these would mirror the original C# logic.
    private static byte[] buildHeaderBytes(int version, int channels, short bitDepth, ColorModes colorMode) {
        // TODO: implement actual header bytes construction.
        return new byte[0];
    }

    protected static byte[] buildColorDataSection(byte[] data) {
        // TODO: implement actual color data section construction.
        return new byte[0];
    }

    private static byte[] buildResourcesPayload(int[] resourceIds, byte[] data) {
        // TODO: implement actual resources payload construction.
        return new byte[0];
    }

    protected static byte[] buildImageDataSection(CompressionMethod compression, byte[] payload) {
        // TODO: implement actual image data section construction.
        return new byte[0];
    }
}
