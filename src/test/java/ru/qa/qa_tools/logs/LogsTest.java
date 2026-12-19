package ru.qa.qa_tools.logs;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.qa.qa_tools.core.ToolResult;
import ru.qa.qa_tools.model.EngineType;
import ru.qa.qa_tools.model.LogEntry;
import ru.qa.qa_tools.model.LogLevel;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class LogsTest {

    private static Path writeLog(Path dir, String content) throws Exception {
        Path p = dir.resolve("game.log");
        Files.writeString(p, content);
        return p;
    }

    // --- UnityLogParser ---

    @Test
    void unityExceptionNoTimestamp() {
        Optional<LogEntry> e = new UnityLogParser().parseLine("NullReferenceException: Boom");
        assertTrue(e.isPresent());
        assertEquals(LogLevel.ERROR, e.get().level());
        assertEquals("NullReferenceException", e.get().errorType());
        assertEquals("Boom", e.get().message());
    }

    @Test
    void unityExceptionWithTimestamp() {
        Optional<LogEntry> e = new UnityLogParser()
                .parseLine("[2026-10-23 12:00:01] NullReferenceException: Boom");
        assertTrue(e.isPresent());
        assertEquals(LogLevel.ERROR, e.get().level());
        assertEquals("NullReferenceException", e.get().errorType());
    }

    @Test
    void unityExplicitErrorLevel() {
        Optional<LogEntry> e = new UnityLogParser()
                .parseLine("[2026-10-23 12:00:01] ERROR: Something failed: details");
        assertTrue(e.isPresent());
        assertEquals(LogLevel.ERROR, e.get().level());
        assertEquals("Something failed", e.get().errorType());
    }

    @Test
    void unityWarnAndInfo() {
        UnityLogParser p = new UnityLogParser();
        assertEquals(LogLevel.WARN, p.parseLine("WARN: careful").orElseThrow().level());
        assertEquals(LogLevel.INFO, p.parseLine("INFO: ok").orElseThrow().level());
    }

    @Test
    void unityNonMatchingLineReturnsEmpty() {
        assertTrue(new UnityLogParser().parseLine("just text").isEmpty());
    }

    // --- UnrealLogParser ---

    @Test
    void unrealErrorLine() {
        String line = "[2026.10.23-12.00.01:123][  0]LogTemp: Error: Something went wrong";
        Optional<LogEntry> e = new UnrealLogParser().parseLine(line);
        assertTrue(e.isPresent());
        assertEquals(LogLevel.ERROR, e.get().level());
        assertEquals("LogTemp", e.get().errorType());
        assertEquals("Something went wrong", e.get().message());
    }

    @Test
    void unrealWarningLine() {
        String line = "[2026.10.23-12.00.01:123][  0]LogTemp: Warning: Careful";
        assertEquals(LogLevel.WARN, new UnrealLogParser().parseLine(line).orElseThrow().level());
    }

    @Test
    void unrealDisplayIsInfo() {
        String line = "[2026.10.23-12.00.01:123][  0]LogNet: Display: Info";
        assertEquals(LogLevel.INFO, new UnrealLogParser().parseLine(line).orElseThrow().level());
    }

    // --- FallbackLogParser ---

    @Test
    void fallbackHandlesBothFormats() {
        FallbackLogParser p = new FallbackLogParser();
        assertTrue(p.parseLine("[2026.10.23-12.00.01:123][  0]LogTemp: Error: x").isPresent());
        assertTrue(p.parseLine("NullReferenceException: y").isPresent());
    }

    // --- LogParserFactory / detectEngine ---

    @Test
    void detectEngineUnityWithTimestamp(@TempDir Path dir) throws Exception {
        Path p = writeLog(dir,
                "[2026-10-23 12:00:01] NullReferenceException: Boom\n" +
                        "[2026-10-23 12:00:02] ERROR: Another\n");
        assertEquals(EngineType.UNITY, new LogParserFactory().detectEngine(p));
    }

    @Test
    void detectEngineUnreal(@TempDir Path dir) throws Exception {
        Path p = writeLog(dir,
                "[2026.10.23-12.00.01:123][  0]LogTemp: Error: First\n" +
                        "[2026.10.23-12.00.02:123][  0]LogGame: Warning: Second\n");
        assertEquals(EngineType.UNREAL, new LogParserFactory().detectEngine(p));
    }

    @Test
    void detectEngineUnknownForEmpty(@TempDir Path dir) throws Exception {
        Path p = writeLog(dir, "");
        assertEquals(EngineType.UNKNOWN, new LogParserFactory().detectEngine(p));
    }

    // --- LogAnalysisService / LogAnalyzerTool ---

    @Test
    void analyzeUnityLogGroupsErrors(@TempDir Path dir) throws Exception {
        Path p = writeLog(dir,
                "[2026-10-23 12:00:01] NullReferenceException: One\n" +
                        "[2026-10-23 12:00:02] NullReferenceException: Two\n" +
                        "[2026-10-23 12:00:03] ERROR: Something failed: details\n" +
                        "[2026-10-23 12:00:04] WARN: ignore me\n" +
                        "[2026-10-23 12:00:05] INFO: ignore me too\n");
        LogAnalysisResult r = new LogAnalysisService(new LogParserFactory()).analyze(p);
        assertEquals(3, r.totalErrors());
        assertEquals(2, r.uniqueErrorTypes());
        assertEquals(2, r.errorsByType().get("NullReferenceException").size());
    }

    @Test
    void analyzeMissingFileThrows(@TempDir Path dir) {
        assertThrows(java.io.IOException.class,
                () -> new LogAnalysisService(new LogParserFactory())
                        .analyze(dir.resolve("no.log")));
    }

    @Test
    void toolSuccessOnUnityLog(@TempDir Path dir) throws Exception {
        Path p = writeLog(dir, "[2026-10-23 12:00:01] ERROR: Boom\n");
        ToolResult r = new LogAnalyzerTool(p, 10).execute();
        assertTrue(r.isSuccess());
        assertTrue(r.getMessage().contains("Всего ошибок: 1"));
    }

    @Test
    void toolFailsOnMissingFile(@TempDir Path dir) {
        ToolResult r = new LogAnalyzerTool(dir.resolve("no.log"), 10).execute();
        assertFalse(r.isSuccess());
        assertTrue(r.getMessage().contains("не найден"));
    }
}
