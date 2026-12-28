package org.aspose.psd.composite;
import org.aspose.psd.Image;
import org.aspose.psd.PsdImage;
import org.aspose.psd.CompressionMethod;
import org.aspose.psd.coreexceptions.PsdLoadException;
import org.aspose.psd.sections.ImageDataKind;
import org.aspose.psd.helpers.PsdTestFixtureBase;
import org.aspose.psd.sections.PsdHeader;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.junit.jupiter.params.provider.Arguments;

import java.io.RandomAccessFile;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

public final class CompositeFixtureTests extends PsdTestFixtureBase {

    public static final class Pixel {
        public final byte r;
        public final byte g;
        public final byte b;

        public Pixel(byte r, byte g, byte b) {
            this.r = r;
            this.g = g;
            this.b = b;
        }
    }

    /** The top row is red, green and blue. The bottom row is yellow, purple and orange.
     * All 18 channel values are distinct so tests can detect swapped rows, columns or channels. */
    public static final Pixel[][] EXPECTED_PIXELS = {
        { new Pixel((byte) 255, (byte) 10, (byte) 20), new Pixel((byte) 15, (byte) 250, (byte) 25), new Pixel((byte) 30, (byte) 35, (byte) 245) },
        { new Pixel((byte) 240, (byte) 235, (byte) 40), new Pixel((byte) 150, (byte) 45, (byte) 230), new Pixel((byte) 225, (byte) 125, (byte) 50) }
    };

    private static Stream<Arguments> loadCompositeFixtureProvider() {
        return Stream.of(
            Arguments.of("composite-raw.psd", PsdHeader.PSD_VERSION, CompressionMethod.Raw),
            Arguments.of("composite-raw.psb", PsdHeader.PSB_VERSION, CompressionMethod.Raw),
            Arguments.of("composite-rle.psd", PsdHeader.PSD_VERSION, CompressionMethod.RLE),
            Arguments.of("composite-rle.psb", PsdHeader.PSB_VERSION, CompressionMethod.RLE),
            Arguments.of("composite-zip.psd", PsdHeader.PSD_VERSION, CompressionMethod.Raw),
            Arguments.of("composite-zip-prediction.psd", PsdHeader.PSD_VERSION, CompressionMethod.Raw)
        );
    }

    @ParameterizedTest
    @MethodSource("loadCompositeFixtureProvider")
    public void Load_CompositeFixture_HasExpectedImageData(String fileName, short version, CompressionMethod compression) throws IOException {
        try (Image image = Image.load(getTestDataPath(fileName))) {
            PsdImage psd = (PsdImage) image;

            assertEquals(version, psd.getHeader().getVersion());
            assertEquals(EXPECTED_PIXELS[0].length, psd.getWidth());
            assertEquals(EXPECTED_PIXELS.length, psd.getHeight());
            assertEquals(org.aspose.psd.ColorModes.Rgb, psd.getColorMode());
            assertEquals(3, psd.getChannelsCount());
            assertEquals(8, psd.getBitsPerChannel());
            assertEquals(compression, psd.getCompression());
            assertFalse(psd.usesPrediction());

            var data = psd.getImageDataInfo();
            if (compression == CompressionMethod.Raw) {
                assertEquals(3 * EXPECTED_PIXELS.length * EXPECTED_PIXELS[0].length, data.getCompressedPayloadLength());
            } else if (compression == CompressionMethod.RLE) {
                assertEquals(version == PsdHeader.PSD_VERSION ? 2 : 4, data.getRowLengthFieldSize());
                assertEquals(List.of(4L, 5L, 4L, 4L, 5L, 4L), data.getRowByteCounts());
                assertEquals(26, data.getCompressedPayloadLength());
            }
        }
    }

    @ParameterizedTest
    @EnumSource(value = CompressionMethod.class, names = {"ZipWithoutPrediction", "ZipWithPrediction"})
    public void Load_SyntheticZipComposite_ReportsCompression(CompressionMethod compression) throws IOException, PsdLoadException {
        byte[] zipBytes = buildZipComposite(compression);
        try (var stream = new java.io.ByteArrayInputStream(zipBytes);
             Image image = Image.load(stream)) {
            PsdImage psd = (PsdImage) image;

            assertEquals(compression, psd.getCompression());
            assertEquals(ImageDataKind.Zip, psd.getImageDataInfo().getKind());
            assertEquals(27, psd.getImageDataInfo().getCompressedPayloadLength());
            assertEquals(compression == CompressionMethod.ZipWithPrediction, psd.usesPrediction());
        }
    }

    /** Builds a PSD in memory with ZIP compression applied to the saved image itself.
     * Photoshop 2025 rejected these files, so they are used only to test how FOSS handles ZIP. */
    protected static byte[] buildZipComposite(CompressionMethod compression) throws IOException {
        String payload;
        switch (compression) {
            case ZipWithoutPrediction:
                payload = "eJz7zy/3YdpDrl/Kr3VrRSS/ajwzAgBXeQiy";
                break;
            case ZipWithPrediction:
                payload = "eJz7L8D/YZk31wfN104BIqx3NPb5AABOGQfH";
                break;
            default:
                throw new IllegalArgumentException("Unsupported compression: " + compression);
        }

        try (ByteArrayOutputStream stream = new ByteArrayOutputStream()) {
            stream.write(buildHeaderBytes(PsdHeader.PSD_VERSION, 3, 2));
            stream.write(new byte[12]); // Empty color data, resources and layer/mask sections.
            stream.write(buildImageDataSection(compression, Base64.getDecoder().decode(payload)));
            return stream.toByteArray();
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "composite-raw.psd",
        "composite-raw.psb",
        "composite-zip.psd",
        "composite-zip-prediction.psd"
    })
    public void RawFixture_MatchesExpectedPixels(String fileName) throws IOException {
        try (RandomAccessFile raf = new RandomAccessFile(getTestDataPath(fileName), "r")) {
            long expectedLength = 3L * EXPECTED_PIXELS.length * EXPECTED_PIXELS[0].length;
            raf.seek(raf.length() - expectedLength);

            for (Pixel[] row : EXPECTED_PIXELS) {
                for (Pixel p : row) {
                    assertEquals(p.r & 0xFF, raf.readUnsignedByte());
                }
            }
            for (Pixel[] row : EXPECTED_PIXELS) {
                for (Pixel p : row) {
                    assertEquals(p.g & 0xFF, raf.readUnsignedByte());
                }
            }
            for (Pixel[] row : EXPECTED_PIXELS) {
                for (Pixel p : row) {
                    assertEquals(p.b & 0xFF, raf.readUnsignedByte());
                }
            }
        }
    }
}
