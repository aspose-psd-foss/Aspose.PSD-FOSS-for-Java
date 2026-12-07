---
id: "aspose-psd-foss-for-java-26-11-release-notes"
slug: "aspose-psd-foss-for-java-26-11-release-notes"
linktitle: "Aspose.PSD FOSS for Java 26.11 - Release Notes"
title: "Aspose.PSD FOSS for Java 26.11 - Release Notes"
description: "Aspose.PSD FOSS for Java 26.11 - Release Notes – the latest updates and examples."
---

This page contains release notes for [Aspose.PSD FOSS for Java 26.11](https://search.maven.org/artifact/org.aspose.psd/aspose-psd-foss-java)

# Release Aspose.PSD FOSS for Java 26.11

| **Key**       | **Summary**                                                                               | **Category** |
|:--------------|:------------------------------------------------------------------------------------------|:-------------|
| PSDFOSS-2     | Report errors for corrupted PSD image resources in Aspose.PSD FOSS                            | Feature |

This product provides functionality for PSD/PSB file processing. It is a simple library that helps you get started working with PSD and PSB files quickly. The first version focuses primarily on metadata exploration.

Please note that Aspose also offers the enterprise-quality Aspose.PSD, which additionally supports the AI file format, the ability to modify layers, masks, groups, effects, smart objects, and much more, as well as rendering of changes. So if the functionality of the FOSS version is not sufficient for your needs, visit https://releases.aspose.com/psd/ (available for .NET, Java, and Python).

## **Public API Changes**

# **Added APIs:**
- None

# **Removed APIs:**
- None

## **Usage examples:**

**PSDFOSS-2. Report errors for corrupted PSD image resources in Aspose.PSD FOSS**

{{< highlight java >}}
static void assertMalformedBlock(byte[] bytes, long sectionEnd, long blockOffset, String reason) {
    try (InputStream stream = new ByteArrayInputStream(bytes);
         BigEndianReader reader = new BigEndianReader(stream, /*leaveOpen=*/true)) {
        
        reader.seek(blockOffset, SeekOrigin.BEGIN);
        PsdLoadException exception = assertThrows(PsdLoadException.class,
                () -> UnknownResource.load(reader, sectionEnd));
        assertTrue(exception.getMessage().contains("offset " + blockOffset),
                "expected message to contain 'offset " + blockOffset + "', was: "
                        + exception.getMessage());
        assertTrue(exception.getMessage().contains(reason),
                "expected message to contain '" + reason + "', was: "
                        + exception.getMessage());
    } catch (IOException e) {
        throw new AssertionError("Unexpected I/O failure in assertMalformedBlock", e);
    }
}

static byte[] buildResourcesPayload(List<TestResourceBlock> blocks) {
    ByteArrayOutputStream stream = new ByteArrayOutputStream();
    
    for (TestResourceBlock block : blocks) {
        stream.write("8BIM".getBytes(StandardCharsets.US_ASCII), 0, 4);
        
        // Write resource ID (16-bit big-endian)
        stream.write((block.resourceId >> 8) & 0xFF);
        stream.write(block.resourceId & 0xFF);
        
        // Write Pascal string name
        byte[] nameBytes = block.name.getBytes(StandardCharsets.US_ASCII);
        stream.write(nameBytes.length);
        stream.write(nameBytes, 0, nameBytes.length);
        if ((nameBytes.length + 1) % 2 != 0) {
            stream.write(0);  // Padding byte
        }
        
        // Write data length (32-bit big-endian)
        stream.write((block.data.length >> 24) & 0xFF);
        stream.write((block.data.length >> 16) & 0xFF);
        stream.write((block.data.length >> 8) & 0xFF);
        stream.write(block.data.length & 0xFF);
        
        // Write data
        stream.write(block.data, 0, block.data.length);
        if (block.data.length % 2 == 1) {
            stream.write(0);  // Padding byte
        }
    }
    
    return stream.toByteArray();
}

// Test examples
byte[] block = buildResourcesPayload(Arrays.asList(
    new TestResourceBlock(ImageResourceIds.GLOBAL_ANGLE, "glba", new byte[]{1})));
assertMalformedBlock(block, 12, 0, "payload length");
assertMalformedBlock(block, 16, 0, "payload");

{{< /highlight >}}
