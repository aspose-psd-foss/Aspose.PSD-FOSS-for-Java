---
id: "aspose-psd-foss-for-java-26-12-release-notes"
slug: "aspose-psd-foss-for-java-26-12-release-notes"
linktitle: "Aspose.PSD FOSS for Java 26.12 - Release Notes"
title: "Aspose.PSD FOSS for Java 26.12 - Release Notes"
description: "Aspose.PSD FOSS for Java 26.12 - Release Notes – the latest updates and examples."
---

This page contains release notes for [Aspose.PSD FOSS for Java 26.12](https://central.sonatype.com/artifact/org.aspose/aspose-psd-foss)

# Release Aspose.PSD FOSS for Java 26.12

| **Key**       | **Summary**                                                                               | **Category** |
|:--------------|:------------------------------------------------------------------------------------------|:-------------|
| PSDFOSS-4     | Support of the export from PSD to PNG file                                                | Feature      |

This product provides functionality for PSD/PSB file processing. It is a simple library that helps you get started working with PSD and PSB files quickly. The first version focuses primarily on metadata exploration.

Please note that Aspose also offers the enterprise-quality Aspose.PSD, which additionally supports the AI file format, the ability to modify layers, masks, groups, effects, smart objects, and much more, as well as rendering of changes. So if the functionality of the FOSS version is not sufficient for your needs, visit https://releases.aspose.com/psd/ (available for .NET, Java, and Python).

## **Public API Changes**

# **Added APIs:**
- `M:Aspose.PSD.Image.Save(System.String,Aspose.PSD.ImageOptionsBase)`
- `M:Aspose.PSD.Image.Save(System.String,Aspose.PSD.ImageOptionsBase,Aspose.PSD.Rectangle)`
- `M:Aspose.PSD.Image.Save(System.IO.Stream,Aspose.PSD.ImageOptionsBase)`
- `M:Aspose.PSD.Image.Save(System.IO.Stream,Aspose.PSD.ImageOptionsBase,Aspose.PSD.Rectangle)`
- `T:Aspose.PSD.ImageOptionsBase`
- `M:Aspose.PSD.ImageOptionsBase.#ctor`
- `M:Aspose.PSD.ImageOptionsBase.Dispose`
- `T:Aspose.PSD.ImageOptions.PngOptions`
- `M:Aspose.PSD.ImageOptions.PngOptions.#ctor`
- `T:Aspose.PSD.CoreExceptions.ImageException`
- `M:Aspose.PSD.CoreExceptions.ImageException.#ctor(System.String)`
- `M:Aspose.PSD.CoreExceptions.ImageException.#ctor(System.String,System.Exception)`
- `T:Aspose.PSD.CoreExceptions.ImageSaveException`
- `M:Aspose.PSD.CoreExceptions.ImageSaveException.#ctor(System.String)`
- `M:Aspose.PSD.CoreExceptions.ImageSaveException.#ctor(System.String,System.Exception)`

# **Removed APIs:**
- None

## **Usage examples:**

**PSDFOSS-4. Support of the export from PSD to PNG file**

{{< highlight java >}}
import org.aspose.psd.Image;
import org.aspose.psd.ImageOptions.PngOptions;

public class ExportPsdToPng {
    public static void main(String[] args) throws Exception {
        String inputPath = "input.psd";
        String outputPath = "output.png";

        try (Image image = Image.load(inputPath)) {
            // Export the whole canvas to PNG
            image.save(outputPath, new PngOptions());
        }

        System.out.println("PSD exported to PNG: " + outputPath);
    }
}
{{< /highlight >}}

**Advanced export with area selection**

{{< highlight java >}}
import org.aspose.psd.Image;
import org.aspose.psd.ImageOptions.PngOptions;
import org.aspose.psd.Rectangle;

public class ExportPsdAreaToPng {
    public static void main(String[] args) throws Exception {
        String inputPath = "input.psd";
        String outputPath = "output-crop.png";

        try (Image image = Image.load(inputPath)) {
            // Export only a specific area of the image (x, y, width, height)
            Rectangle area = new Rectangle(10, 10, 100, 100);
            image.save(outputPath, new PngOptions(), area);
        }

        System.out.println("Cropped PSD exported to PNG: " + outputPath);
    }
}
{{< /highlight >}}

**Export to stream**

{{< highlight java >}}
import org.aspose.psd.Image;
import org.aspose.psd.ImageOptions.PngOptions;
import java.io.ByteArrayOutputStream;
import java.io.FileOutputStream;

public class ExportPsdToPngStream {
    public static void main(String[] args) throws Exception {
        String inputPath = "input.psd";

        try (Image image = Image.load(inputPath)) {
            try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
                // Export to a memory stream
                image.save(outputStream, new PngOptions());
                byte[] pngBytes = outputStream.toByteArray();
                // Write the bytes to a file (or any other destination)
                try (FileOutputStream fos = new FileOutputStream("output-stream.png")) {
                    fos.write(pngBytes);
                }
            }
        }

        System.out.println("PSD exported to PNG via stream");
    }
}
{{< /highlight >}}
