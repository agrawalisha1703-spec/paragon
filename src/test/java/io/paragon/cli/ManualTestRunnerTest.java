package io.paragon.cli;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.parallel.ResourceLock;
import org.junit.jupiter.api.parallel.Resources;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ResourceLock(Resources.SYSTEM_OUT)
class ManualTestRunnerTest {
    @Test
    void testMain_help_printsUsageOptionsAndExample() {
        String output = runCli("--help");

        assertTrue(output.startsWith("Usage:"));
        assertTrue(output.contains("Options:"));
        assertTrue(output.contains("--version"));
        assertTrue(output.contains("Example:"));
    }

    @Test
    void testMain_version_printsOnlyVersion() {
        String version = ManualTestRunner.class.getPackage().getImplementationVersion();

        assertEquals("Paragon " + (version == null ? "unknown" : version),
                runCli("--version").strip());
    }

    private String runCli(String option) {
        PrintStream originalOut = System.out;
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        try (PrintStream output = new PrintStream(captured, true, StandardCharsets.UTF_8)) {
            System.setOut(output);
            ManualTestRunner.main(new String[] {option});
        } finally {
            System.setOut(originalOut);
        }
        return captured.toString(StandardCharsets.UTF_8);
    }
}
