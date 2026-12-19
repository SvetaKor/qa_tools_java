package ru.qa.qa_tools.runs;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.qa.qa_tools.core.ToolResult;
import ru.qa.qa_tools.model.DiffItem;
import ru.qa.qa_tools.model.TestResultStatus;
import ru.qa.qa_tools.model.TestRunResult;
import ru.qa.qa_tools.support.FakeRepository;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class RunsTest {

    private static Path json(Path dir, String name, String content) throws Exception {
        Path p = dir.resolve(name);
        Files.writeString(p, content);
        return p;
    }

    @Test
    void parseStatusMapsKnownAndUnknown() {
        assertEquals(TestResultStatus.PASSED, JsonRunLoader.parseStatus("PASSED"));
        assertEquals(TestResultStatus.FAILED, JsonRunLoader.parseStatus("failed"));
        assertEquals(TestResultStatus.OTHER, JsonRunLoader.parseStatus("WHATEVER"));
        assertEquals(TestResultStatus.OTHER, JsonRunLoader.parseStatus(null));
    }

    @Test
    void compareDetectsRegression() {
        RunComparator c = new MapBasedRunComparator();
        List<TestRunResult> prev = List.of(
                new TestRunResult("TC-1", TestResultStatus.PASSED),
                new TestRunResult("TC-2", TestResultStatus.PASSED));
        List<TestRunResult> curr = List.of(
                new TestRunResult("TC-1", TestResultStatus.PASSED),
                new TestRunResult("TC-2", TestResultStatus.FAILED));
        List<DiffItem> diff = c.compare(prev, curr);
        assertEquals(1, diff.size());
        assertEquals("TC-2", diff.get(0).testCaseId());
        assertEquals(TestResultStatus.PASSED, diff.get(0).prevResult());
        assertEquals(TestResultStatus.FAILED, diff.get(0).currResult());
    }

    @Test
    void compareNoDiffWhenSame() {
        RunComparator c = new MapBasedRunComparator();
        List<TestRunResult> r = List.of(new TestRunResult("TC-1", TestResultStatus.PASSED));
        assertTrue(c.compare(r, r).isEmpty());
    }

    @Test
    void compareIgnoresNewAndRemovedCases() {
        RunComparator c = new MapBasedRunComparator();
        List<TestRunResult> prev = List.of(
                new TestRunResult("TC-1", TestResultStatus.PASSED),
                new TestRunResult("TC-OLD", TestResultStatus.FAILED));
        List<TestRunResult> curr = List.of(
                new TestRunResult("TC-1", TestResultStatus.PASSED),
                new TestRunResult("TC-NEW", TestResultStatus.FAILED));
        assertTrue(c.compare(prev, curr).isEmpty());
    }

    @Test
    void compareWarnsOnDuplicateInPrev() {
        PrintStream original = System.err;
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        System.setErr(new PrintStream(buf));
        try {
            new MapBasedRunComparator().compare(
                    List.of(new TestRunResult("TC-1", TestResultStatus.PASSED),
                            new TestRunResult("TC-1", TestResultStatus.FAILED)),
                    List.of());
            assertTrue(buf.toString().contains("дубликат"));
        } finally {
            System.setErr(original);
        }
    }

    @Test
    void jsonLoaderReadsValidFile(@TempDir Path dir) throws Exception {
        Path p = json(dir, "run.json",
                "[{\"test_case_id\":\"TC-1\",\"result\":\"PASSED\"}," +
                        "{\"test_case_id\":\"TC-2\",\"result\":\"FAILED\"}]");
        List<TestRunResult> r = new JsonRunLoader().load(p);
        assertEquals(2, r.size());
        assertEquals("TC-1", r.get(0).testCaseId());
        assertEquals(TestResultStatus.FAILED, r.get(1).result());
    }

    @Test
    void jsonLoaderRejectsNonArray(@TempDir Path dir) throws Exception {
        Path p = json(dir, "bad.json", "{\"a\":1}");
        assertThrows(java.io.IOException.class, () -> new JsonRunLoader().load(p));
    }

    @Test
    void jsonLoaderRejectsMissingFields(@TempDir Path dir) throws Exception {
        Path p = json(dir, "bad.json", "[{\"test_case_id\":\"TC-1\"}]");
        assertThrows(java.io.IOException.class, () -> new JsonRunLoader().load(p));
    }

    @Test
    void toolWritesDiff(@TempDir Path dir) throws Exception {
        Path prev = json(dir, "prev.json", "[{\"test_case_id\":\"TC-1\",\"result\":\"PASSED\"}]");
        Path curr = json(dir, "curr.json", "[{\"test_case_id\":\"TC-1\",\"result\":\"FAILED\"}]");
        Path out = dir.resolve("diff.json");
        ToolResult r = new RunComparatorTool(prev, curr, out).execute();
        assertTrue(r.isSuccess());
        assertTrue(Files.readString(out).contains("TC-1"));
    }

    @Test
    void toolFromDbUsesRepository(@TempDir Path dir) {
        FakeRepository repo = new FakeRepository();
        repo.runResults = List.of(new TestRunResult("TC-1", TestResultStatus.FAILED));
        ToolResult r = new RunComparatorTool(null, null, null, true, 1L, 2L, repo).execute();
        assertTrue(r.isSuccess());
        assertTrue(r.getMessage().contains("Расхождений:       0"));
    }
}
