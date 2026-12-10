package cn.fish.cloud.classbuddy.spike.speech;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DotEnvTest {

    @Test
    void parsesCommentsExportAndQuotes(@TempDir Path dir) throws IOException {
        Path file = dir.resolve(".env");
        Files.writeString(file, """
                # comment
                A=1
                export B="two"
                C='three'
                empty=
                """);

        Map<String, String> env = DotEnv.load(file);
        assertEquals("1", env.get("A"));
        assertEquals("two", env.get("B"));
        assertEquals("three", env.get("C"));
        assertEquals("", env.get("empty"));
    }

    @Test
    void missingFileReturnsEmpty(@TempDir Path dir) {
        assertTrue(DotEnv.load(dir.resolve("missing.env")).isEmpty());
    }
}
