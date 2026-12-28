package org.aspose.psd;

import org.aspose.psd.coreexceptions.ImageSaveException;
import org.aspose.psd.coreexceptions.PsdLoadException;

import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Objects;

/**
 * Provides the Aspose.PSD-compatible base image entry point for loading PSD/PSB documents.
 */
public abstract class Image implements AutoCloseable {

    @FunctionalInterface
    protected interface StreamWriter {
        void write(OutputStream stream) throws IOException;
    }

    /**
     * Gets the image width in pixels.
     */
    public abstract int getWidth();

    /**
     * Gets the image height in pixels.
     */
    public abstract int getHeight();

    /**
     * Gets the image bounds.
     */
    public Rectangle getBounds() {
        return new Rectangle(0, 0, getWidth(), getHeight());
    }

    /**
     * Loads a new image from the specified file path.
     *
     * @param filePath The file path to load image from.
     * @return The loaded image.
     */
    public static Image load(String filePath) throws IOException {
        return (Image) ImageLoader.load(filePath);
    }

    /**
     * Loads a new image from the specified stream.
     *
     * @param stream The stream to load image from.
     * @return The loaded image.
     */
    public static Image load(InputStream stream) throws IOException, PsdLoadException {
        return (Image) ImageLoader.load(stream);
    }

    /**
     * Saves the image data to the specified file path.
     *
     * @param filePath The destination file path.
     * @throws IOException if an I/O error occurs while saving
     */
    public abstract void save(String filePath) throws IOException;

    /**
     * Saves the image data to the specified stream.
     *
     * @param stream The destination stream.
     * @throws IOException if an I/O error occurs while saving
     */
    public abstract void save(OutputStream stream) throws IOException;

    /**
     * Exports the whole image to a file using the specified format.
     *
     * @param filePath The destination file path.
     * @param options  The export options.
     */
    public void save(String filePath, ImageOptionsBase options) throws IOException, ImageSaveException {
        save(filePath, options, Rectangle.EMPTY);
    }

    /**
     * Exports the requested area to a file.
     *
     * @param filePath        The destination file path.
     * @param options         The export options.
     * @param boundsRectangle The area to export, or {@link Rectangle#EMPTY} for the whole image.
     */
    public final void save(String filePath, ImageOptionsBase options, Rectangle boundsRectangle) throws IOException, ImageSaveException {
        Objects.requireNonNull(filePath, "filePath");
        Objects.requireNonNull(options, "options");
        if (filePath.isEmpty()) {
            throw new IllegalArgumentException("The destination path is empty.");
        }

        try {
            validateExportBounds(boundsRectangle);
        } catch (IllegalArgumentException error) {
            throw new ImageSaveException("Image export failed.", error);
        }

        StreamWriter write = prepareExport(options, boundsRectangle);
        try (OutputStream stream = new FileOutputStream(filePath)) {
            write.write(stream);
        }
    }

    /**
     * Exports the whole image at the current stream position and leaves the stream open.
     *
     * @param stream      The writable destination stream.
     * @param optionsBase The export options.
     */
    public void save(OutputStream stream, ImageOptionsBase optionsBase) throws IOException {
        save(stream, optionsBase, Rectangle.EMPTY);
    }

    /**
     * Exports the requested area at the current stream position and leaves the stream open.
     *
     * @param stream          The writable destination stream.
     * @param optionsBase     The export options.
     * @param boundsRectangle The area to export, or {@link Rectangle#EMPTY} for the whole image.
     */
    public void save(OutputStream stream, ImageOptionsBase optionsBase, Rectangle boundsRectangle) throws IOException {
        Objects.requireNonNull(stream, "stream");
        Objects.requireNonNull(optionsBase, "optionsBase");
        validateExportBounds(boundsRectangle);

        StreamWriter write = prepareExport(optionsBase, boundsRectangle);
        write.write(stream);
    }

    /**
     * Prepares the requested area for export without writing any data.
     */
    protected StreamWriter prepareExport(ImageOptionsBase options, Rectangle boundsRectangle) {
        throw new UnsupportedOperationException(
                "Export with " + options.getClass().getSimpleName() + " is not supported by " + getClass().getSimpleName() + "."
        );
    }

    /**
     * Checks the export dimensions. The area may extend beyond the canvas.
     */
    private static void validateExportBounds(Rectangle boundsRectangle) {
        if (boundsRectangle != null && !boundsRectangle.isEmpty()
                && (boundsRectangle.getWidth() <= 0 || boundsRectangle.getHeight() <= 0)) {
            throw new IllegalArgumentException("The export width and height must be positive.");
        }
    }

    /**
     * Releases resources used by the image.
     */
    public abstract void dispose();

    @Override
    public void close() {
        dispose();
    }
}
