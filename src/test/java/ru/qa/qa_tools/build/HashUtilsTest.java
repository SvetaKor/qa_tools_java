package ru.qa.qa_tools.build;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class HashUtilsTest {

    @Test
    void emptyFileSha256(@TempDir Path dir) throws Exception {
        Path f = dir.resolve("empty.bin");
        Files.write(f, new byte[0]);
        assertEquals(
                "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
                HashUtils.sha256(f));
    }

    @Test
    void helloFileSha256(@TempDir Path dir) throws Exception {
        Path f = dir.resolve("hello.bin");
        Files.write(f, "hello".getBytes());
        assertEquals(
                "2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824",
                HashUtils.sha256(f));
    }

    @Test
    void smallBlockSizeGivesSameResult(@TempDir Path dir) throws Exception {
        Path f = dir.resolve("data.bin");
        Files.write(f, "abcdefghij".getBytes());
        assertEquals(HashUtils.sha256(f, 64 * 1024), HashUtils.sha256(f, 2));
    }
}
