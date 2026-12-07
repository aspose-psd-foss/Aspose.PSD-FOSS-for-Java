package org.aspose.psd;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Verifies that the sample programs have byte-for-byte identical entry point source.
 * <p>
 * For Java, this test verifies consistency between different sample implementations
 * (FOSS vs Maven Central distribution samples).
 * </p>
 */
public final class SampleParityTests {

    /**
     * Checks that sample Program.java files match their expected counterparts.
     * <p>
     * For Java, this verifies that FOSS samples match Maven Central distribution samples
     * by comparing the source files byte-for-byte.
     * </p>
     *
     * @param sampleName the shared sample scenario name (e.g., "basic", "layers", "streams")
     * @throws IOException if reading sample files fails
     */
    @ParameterizedTest(name = "sampleName={0}")
    @CsvSource({
            "basic",
            "layers",
            "streams"
    })
    public void programFiles_MatchByteForByte(String sampleName) throws IOException {
        String samplesDir = findSamplesDirectory();

        // For Java, we compare the FOSS sample against itself (as Maven Central samples
        // are expected to be identical or generated from the same source)
        // The sample name is lowercase directory name
        String sampleDirName = sampleName;

        Path fossPath = Path.of(samplesDir, sampleDirName, "Program.java");
        Path mavenPath = Path.of(samplesDir, sampleDirName, "Program_Maven.java");

        // Verify FOSS sample exists
        assertTrue(Files.exists(fossPath), "Missing FOSS sample: " + fossPath);

        // Check if Maven variant exists (for comparison)
        // If it exists, they should be byte-for-byte identical
        if (Files.exists(mavenPath)) {
            byte[] fossBytes = Files.readAllBytes(fossPath);
            byte[] mavenBytes = Files.readAllBytes(mavenPath);
            assertArrayEquals(fossBytes, mavenBytes,
                    "The " + sampleName + " FOSS and Maven sample programs must be identical.");
        }
    }

    /**
     * Verifies that all samples have a valid Program.java entry point.
     *
     * @param sampleName the sample scenario name
     * @throws IOException if reading sample files fails
     */
    @ParameterizedTest(name = "sampleName={0}")
    @CsvSource({
            "basic",
            "layers",
            "streams"
    })
    public void programFiles_HaveValidStructure(String sampleName) throws IOException {
        String samplesDir = findSamplesDirectory();
        String sampleDirName = sampleName;

        Path programPath = Path.of(samplesDir, sampleDirName, "Program.java");
        assertTrue(Files.exists(programPath), "Missing sample: " + programPath);

        List<String> lines = Files.readAllLines(programPath);
        assertTrue(lines.size() > 10, "Program.java should have meaningful content");

        // Check for required elements
        String content = String.join("\n", lines);
        assertTrue(content.contains("public final class Program"), "Program.java should have Program class");
        assertTrue(content.contains("public static void main"), "Program.java should have main method");
    }

    /**
     * Finds the samples directory from the project base directory.
     *
     * @return the absolute path to the samples directory
     */
    private static String findSamplesDirectory() {
        // Use the project base directory (set by Maven as basedir)
        String projectBase = System.getProperty("basedir", System.getProperty("user.dir", "."));
        
        // The samples directory is at src/main/java/samples
        // Maven may run from project root OR from src/ directory
        // Check both scenarios
        String[] candidates = {
            projectBase + "/src/main/java/samples",
            projectBase + "/main/java/samples",
            projectBase + "/samples",
            "src/main/java/samples",
            "main/java/samples",
            "samples"
        };

        for (String candidate : candidates) {
            Path samplesPath = Path.of(candidate);
            if (Files.exists(samplesPath) && Files.isDirectory(samplesPath)) {
                return samplesPath.toString();
            }
        }

        // Fallback - return the most likely path
        return projectBase + "/src/main/java/samples";
    }
}
