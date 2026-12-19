package ru.qa.qa_tools.build;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.qa.qa_tools.core.ToolResult;
import ru.qa.qa_tools.db.Repository;
import ru.qa.qa_tools.model.BuildIntegrityResult;
import ru.qa.qa_tools.support.FakeRepository;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class BuildIntegrityTest {

    private static Path fileWith(Path dir, byte[] content) throws Exception {
        Path p = dir.resolve("build.bin");
        Files.write(p, content);
        return p;
    }

    @Test
    void okWhenSizeAndHashMatch(@TempDir Path dir) throws Exception {
        byte[] content = "build-content".getBytes();
        Path p = fileWith(dir, content);
        String sha = HashUtils.sha256(p);
        BuildIntegrityChecker checker = new Sha256BuildIntegrityChecker();
        BuildIntegrityResult r = checker.check(p, content.length, sha);
        assertTrue(r.ok());
        assertEquals("проверка целостности пройдена", r.reason());
    }

    @Test
    void failOnSizeMismatch(@TempDir Path dir) throws Exception {
        byte[] content = "abc".getBytes();
        Path p = fileWith(dir, content);
        String sha = HashUtils.sha256(p);
        BuildIntegrityResult r = new Sha256BuildIntegrityChecker().check(p, content.length + 1, sha);
        assertFalse(r.ok());
        assertTrue(r.reason().contains("неверный размер"));
    }

    @Test
    void failOnHashMismatch(@TempDir Path dir) throws Exception {
        byte[] content = "abc".getBytes();
        Path p = fileWith(dir, content);
        BuildIntegrityResult r = new Sha256BuildIntegrityChecker().check(p, content.length, "0".repeat(64));
        assertFalse(r.ok());
        assertTrue(r.reason().contains("неверная контрольная сумма"));
    }

    @Test
    void failWhenFileMissing(@TempDir Path dir) {
        BuildIntegrityResult r = new Sha256BuildIntegrityChecker()
                .check(dir.resolve("nope.bin"), 0, "0".repeat(64));
        assertFalse(r.ok());
        assertTrue(r.reason().contains("не найден"));
    }

    @Test
    void failWhenPathIsDirectory(@TempDir Path dir) {
        BuildIntegrityResult r = new Sha256BuildIntegrityChecker()
                .check(dir, 0, "0".repeat(64));
        assertFalse(r.ok());
        assertTrue(r.reason().contains("не является файлом"));
    }

    @Test
    void acceptsUppercaseHashAndWhitespace(@TempDir Path dir) throws Exception {
        byte[] content = "x".getBytes();
        Path p = fileWith(dir, content);
        String sha = HashUtils.sha256(p);
        assertTrue(new Sha256BuildIntegrityChecker()
                .check(p, content.length, "  " + sha.toUpperCase() + "  ").ok());
    }

    @Test
    void toolSuccessReturnsZeroExit(@TempDir Path dir) throws Exception {
        byte[] content = "ok".getBytes();
        Path p = fileWith(dir, content);
        String sha = HashUtils.sha256(p);
        ToolResult r = new BuildIntegrityTool(p, (long) content.length, sha).execute();
        assertTrue(r.isSuccess());
        assertTrue(r.getMessage().startsWith("[OK]"));
    }

    @Test
    void toolFailureWhenHashWrong(@TempDir Path dir) throws Exception {
        byte[] content = "ok".getBytes();
        Path p = fileWith(dir, content);
        ToolResult r = new BuildIntegrityTool(p, (long) content.length, "0".repeat(64)).execute();
        assertFalse(r.isSuccess());
        assertTrue(r.getMessage().startsWith("[FAIL]"));
    }

    @Test
    void validateRejectsMissingSha() {
        ToolResult r = new BuildIntegrityTool(Path.of("x"), 1L, "  ").execute();
        assertFalse(r.isSuccess());
        assertTrue(r.getMessage().contains("SHA-256"));
    }

    @Test
    void validateRejectsNegativeSize() {
        ToolResult r = new BuildIntegrityTool(Path.of("x"), -1L, "0".repeat(64)).execute();
        assertFalse(r.isSuccess());
        assertTrue(r.getMessage().contains("неотрицательным"));
    }

    @Test
    void toolWithBuildIdReadsFromRepositoryAndUpdatesStatus(@TempDir Path dir) throws Exception {
        byte[] content = "abc".getBytes();
        Path p = fileWith(dir, content);
        String sha = HashUtils.sha256(p);

        FakeRepository repo = new FakeRepository();
        repo.buildToReturn = new Repository.BuildRow(1L, sha, content.length, p.toString(), "CREATED");

        ToolResult r = new BuildIntegrityTool(p, null, null, 1L, true, repo).execute();
        assertTrue(r.isSuccess());
        assertEquals(1, repo.statusUpdates.size());
        assertArrayEquals(new String[]{"1", "VERIFIED"}, repo.statusUpdates.get(0));
    }

    @Test
    void toolWithBuildIdMarksCorruptedOnMismatch(@TempDir Path dir) throws Exception {
        Path p = fileWith(dir, "abc".getBytes());
        FakeRepository repo = new FakeRepository();
        repo.buildToReturn = new Repository.BuildRow(2L, "0".repeat(64), 3L, p.toString(), "CREATED");

        ToolResult r = new BuildIntegrityTool(p, null, null, 2L, true, repo).execute();
        assertFalse(r.isSuccess());
        assertArrayEquals(new String[]{"2", "CORRUPTED"}, repo.statusUpdates.get(0));
    }
}
