package org.aspose.psd.png;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.stream.Stream;

import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import org.aspose.psd.Image;
import org.aspose.psd.ImageOptions.PngOptions;
import org.aspose.psd.PsdImage;
import org.aspose.psd.Rectangle;
import org.aspose.psd.composite.CompositeFixtureTests;
import org.aspose.psd.coreexceptions.ImageSaveException;
import org.aspose.psd.coreexceptions.PsdLoadException;
import org.aspose.psd.helpers.PsdTestFixtureBase;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

public final class PngExportTests extends PsdTestFixtureBase {

    private static final String[] DOCUMENTS = {
            "composite-raw.psd", "composite-rle.psd", "composite-raw.psb", "composite-rle.psb"
    };

    private static final Rectangle[] AREAS = {
            null,
            Rectangle.EMPTY,
            new Rectangle(1, 1, 2, 1),
            new Rectangle(-1, 0, 3, 2),
            new Rectangle(0, -1, 3, 2),
            new Rectangle(-1, -1, 5, 4),
            new Rectangle(2, 1, 2, 2),
            new Rectangle(3, 0, 1, 2),
            new Rectangle(0, 2, 3, 1),
            new Rectangle(-4, -3, 2, 2),
            new Rectangle(Integer.MAX_VALUE, 0, 2, 1),
            new Rectangle(0, Integer.MAX_VALUE, 1, 2)
    };

    private static Stream<Arguments> requestedAreaParams() {
        return Arrays.stream(DOCUMENTS)
                .flatMap(file -> Arrays.stream(AREAS)
                        .flatMap(area -> Stream.of(true, false)
                                .map(toFile -> Arguments.of(file, area, toFile))));
    }

    @ParameterizedTest
    @MethodSource("requestedAreaParams")
    public void Save_RequestedArea_MatchesReferencePixels(String fileName, Rectangle area, boolean toFile) throws IOException {
        try (Image image = Image.load(getTestDataPath(fileName));
             PngOptions options = new PngOptions()) {

            ImageResult decoded;
            if (toFile) {
                Path path = Paths.get(_testDir, "MatchesReferencePixels.png");
                if (area != null) {
                    image.save(path.toString(), options, area);
                } else {
                    image.save(path.toString(), options);
                }
                try (InputStream file = Files.newInputStream(path)) {
                    decoded = ImageResult.fromStream(file);
                }
            } else {
                decoded = exportToStream(image, options, area);
            }

            assertReferencePixels(decoded, area);
        } catch (ImageSaveException e) {
            throw new RuntimeException(e);
        }
    }

    @ParameterizedTest
    @CsvSource({
            "composite-raw.psd,1",
            "composite-raw.psd,6",
            "composite-raw.psb,1",
            "composite-raw.psb,6"
    })
    public void Save_RawWithTrailingBytes_PreservesPixels(String fileName, int extraBytes) throws IOException {
        byte[] document = Files.readAllBytes(Paths.get(getTestDataPath(fileName)));
        try (PngOptions options = new PngOptions();
             InputStream originalStream = new ByteArrayInputStream(document);
             Image image = Image.load(originalStream)) {

            ImageResult before = exportToStream(image, options);
            assertReferencePixels(before, null);

            int length = document.length;
            byte[] extended = new byte[length + extraBytes];
            System.arraycopy(document, 0, extended, 0, length);
            for (int i = length; i < extended.length; i++) {
                extended[i] = (byte) 0xAB;
            }

            try (InputStream extendedStream = new ByteArrayInputStream(extended);
                 Image modified = Image.load(extendedStream)) {

                ImageResult after = exportToStream(modified, options);
                assertSamePixels(before, after);
            }
        } catch (PsdLoadException e) {
            throw new RuntimeException(e);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"test.psd", "layered.psb"})
    public void Save_LayeredDocument_DecodesEntireCanvas(String fileName) throws IOException {
        try (Image image = Image.load(getTestDataPath(fileName));
             PngOptions options = new PngOptions()) {

            ImageResult decoded = exportToStream(image, options);
            assertEquals(image.getWidth(), decoded.getWidth());
            assertEquals(image.getHeight(), decoded.getHeight());
            assertEquals(ColorComponents.RedGreenBlue, decoded.getComp());
            assertEquals(image.getWidth() * image.getHeight() * 3, decoded.getData().length);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"test.psd", "layered.psb"})
    public void Save_RepeatedPngExport_PreservesPixelsAndDocumentBytes(String fileName) throws IOException, PsdLoadException {
        byte[] original = Files.readAllBytes(Paths.get(getTestDataPath(fileName)));
        try (InputStream source = new ByteArrayInputStream(original);
             Image image = Image.load(source);
             PngOptions options = new PngOptions()) {

            ImageResult first = exportToStream(image, options);
            ImageResult second = exportToStream(image, options);
            assertSamePixels(first, second);

            try (ByteArrayOutputStream saved = new ByteArrayOutputStream()) {
                image.save(saved);
                assertArrayEquals(original, saved.toByteArray());
            }
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"test.psd", "layered.psb"})
    public void Save_PngAfterVisibilityChange_PreservesLayerEditAndComposite(String fileName) throws IOException {
        try (PsdImage image = (PsdImage) Image.load(getTestDataPath(fileName));
             PngOptions options = new PngOptions()) {

            var layer = image.getLayers()[0];
            String layerName = layer.getName();
            boolean newVisibility = !layer.isVisible();
            var originalCompression = image.getCompression();
            byte[] originalPayload = image.getCompositeData();

            ImageResult before = exportToStream(image, options);
            layer.setVisible(newVisibility);
            ImageResult after = exportToStream(image, options);
            assertSamePixels(before, after);

            try (ByteArrayOutputStream saved = new ByteArrayOutputStream()) {
                image.save(saved);
                try (InputStream savedInput = new ByteArrayInputStream(saved.toByteArray())) {
                    PsdImage reloaded = (PsdImage) Image.load(savedInput);
                    var savedLayer = reloaded.getLayers()[0];
                    assertEquals(layerName, savedLayer.getName());
                    assertEquals(newVisibility, savedLayer.isVisible());
                    assertEquals(originalCompression, reloaded.getCompression());
                    assertArrayEquals(originalPayload, reloaded.getCompositeData());
                } catch (PsdLoadException e) {
                    throw new RuntimeException(e);
                }
            }
        }
    }

    private static void assertSamePixels(ImageResult before, ImageResult after) {
        assertEquals(before.getWidth(), after.getWidth());
        assertEquals(before.getHeight(), after.getHeight());
        assertEquals(before.getComp(), after.getComp());
        assertArrayEquals(before.getData(), after.getData());
    }

    private static ImageResult exportToStream(Image image, PngOptions options) throws IOException {
        return exportToStream(image, options, null);
    }

    private static ImageResult exportToStream(Image image, PngOptions options, Rectangle area) throws IOException {
        try (ByteArrayOutputStream stream = new ByteArrayOutputStream()) {
            if (area != null) {
                image.save(stream, options, area);
            } else {
                image.save(stream, options);
            }
            try (InputStream in = new ByteArrayInputStream(stream.toByteArray())) {
                return ImageResult.fromStream(in);
            }
        }
    }

    private static void assertReferencePixels(ImageResult decoded, Rectangle area) {
        CompositeFixtureTests.Pixel black = new CompositeFixtureTests.Pixel((byte) 0, (byte) 0, (byte) 0);
        var colors = CompositeFixtureTests.EXPECTED_PIXELS;
        int width = colors[0].length;
        int height = colors.length;
        Rectangle region = (area != null) ? area : Rectangle.EMPTY;
        if (region.isEmpty()) {
            region = new Rectangle(0, 0, width, height);
        }

        assertEquals(region.getWidth(), decoded.getWidth());
        assertEquals(region.getHeight(), decoded.getHeight());
        assertEquals(ColorComponents.RedGreenBlue, decoded.getComp());

        byte[] data = decoded.getData();
        for (int y = 0; y < region.getHeight(); y++) {
            for (int x = 0; x < region.getWidth(); x++) {
                long sourceX = (long) region.getX() + x;
                long sourceY = (long) region.getY() + y;
                CompositeFixtureTests.Pixel expected;
                if (sourceX >= 0 && sourceX < width && sourceY >= 0 && sourceY < height) {
                    expected = colors[(int) sourceY][(int) sourceX];
                } else {
                    expected = black;
                }
                int index = (y * region.getWidth() + x) * 3;
                byte actualR = data[index];
                byte actualG = data[index + 1];
                byte actualB = data[index + 2];

                final int finalX = x;
                final int finalY = y;
                assertAll(
                        () -> String.format("PNG pixel (%d, %d), canvas (%d, %d)", finalX, finalY, sourceX, sourceY),
                        () -> assertEquals(expected.r, actualR, "Red channel mismatch"),
                        () -> assertEquals(expected.g, actualG, "Green channel mismatch"),
                        () -> assertEquals(expected.b, actualB, "Blue channel mismatch")
                );
            }
        }
    }



    private enum ColorComponents {
        Grey,
        GreyAlpha,
        RedGreenBlue,
        RedGreenBlueAlpha
    }

    private static final class ImageResult {
        private final int width;
        private final int height;
        private final ColorComponents comp;
        private final byte[] data;

        private ImageResult(int width, int height, ColorComponents comp, byte[] data) {
            this.width = width;
            this.height = height;
            this.comp = comp;
            this.data = data;
        }

        public static ImageResult fromStream(InputStream stream) throws IOException {
            BufferedImage img = ImageIO.read(stream);
            if (img == null) {
                throw new IOException("Failed to decode PNG stream");
            }

            int width = img.getWidth();
            int height = img.getHeight();
            boolean hasAlpha = img.getColorModel().hasAlpha();

            // В вашем тесте везде проверяется ColorComponents.RedGreenBlue (3 байта на пиксель)
            ColorComponents comp = hasAlpha ? ColorComponents.RedGreenBlueAlpha : ColorComponents.RedGreenBlue;
            int channels = hasAlpha ? 4 : 3;
            byte[] data = new byte[width * height * channels];

            int idx = 0;
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int argb = img.getRGB(x, y);
                    data[idx++] = (byte) ((argb >> 16) & 0xFF); // R
                    data[idx++] = (byte) ((argb >> 8) & 0xFF);  // G
                    data[idx++] = (byte) (argb & 0xFF);         // B
                    if (hasAlpha) {
                        data[idx++] = (byte) ((argb >> 24) & 0xFF); // A
                    }
                }
            }
            return new ImageResult(width, height, comp, data);
        }

        public int getWidth() { return width; }
        public int getHeight() { return height; }
        public ColorComponents getComp() { return comp; }
        public byte[] getData() { return data; }
    }

}
