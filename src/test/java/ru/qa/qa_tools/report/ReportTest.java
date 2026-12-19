package ru.qa.qa_tools.report;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.qa.qa_tools.core.ToolResult;
import ru.qa.qa_tools.model.Defect;
import ru.qa.qa_tools.model.Priority;
import ru.qa.qa_tools.model.TestReport;
import ru.qa.qa_tools.model.TestResultStatus;
import ru.qa.qa_tools.model.TestRunResult;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class ReportTest {

    @Test
    void reportSummaryAndPassRate() {
        TestReport report = new DefaultReportBuilder().build(
                List.of(new TestRunResult("TC-1", TestResultStatus.PASSED),
                        new TestRunResult("TC-2", TestResultStatus.PASSED),
                        new TestRunResult("TC-3", TestResultStatus.FAILED)),
                List.of(new Defect("B-1", Priority.HIGH),
                        new Defect("B-2", Priority.LOW)),
                Map.of("project", "Game X"));
        Map<String, Object> m = report.toMap();
        @SuppressWarnings("unchecked")
        Map<String, Object> summary = (Map<String, Object>) m.get("summary");
        assertEquals(3, summary.get("total_test_runs"));
        assertEquals(66.67, summary.get("pass_rate_percent"));
        @SuppressWarnings("unchecked")
        Map<String, Object> defects = (Map<String, Object>) m.get("defects");
        assertEquals(2, defects.get("total"));
    }

    @Test
    void skippedNotInPassRateDenominator() {
        TestReport report = new DefaultReportBuilder().build(
                List.of(new TestRunResult("TC-1", TestResultStatus.PASSED),
                        new TestRunResult("TC-2", TestResultStatus.SKIPPED)),
                List.of(), Map.of());
        @SuppressWarnings("unchecked")
        Map<String, Object> summary = (Map<String, Object>) report.toMap().get("summary");
        assertEquals(100.0, summary.get("pass_rate_percent"));
    }

    @Test
    void zeroDenominatorPassRateIsZero() {
        TestReport report = new DefaultReportBuilder().build(
                List.of(new TestRunResult("TC-1", TestResultStatus.SKIPPED)),
                List.of(), Map.of());
        @SuppressWarnings("unchecked")
        Map<String, Object> summary = (Map<String, Object>) report.toMap().get("summary");
        assertEquals(0.0, summary.get("pass_rate_percent"));
    }

    @Test
    void toolWritesReportFromFiles(@TempDir Path dir) throws Exception {
        Path runs = dir.resolve("runs.json");
        Files.writeString(runs, "[{\"test_case_id\":\"TC-1\",\"result\":\"FAILED\"}]");
        Path defects = dir.resolve("def.json");
        Files.writeString(defects, "[{\"bug_id\":\"B-1\",\"priority\":\"HIGH\"}]");
        Path out = dir.resolve("report.json");

        ToolResult r = new ReportBuilderTool(runs, defects, out, Map.of("project", "Game X")).execute();
        assertTrue(r.isSuccess());
        String content = Files.readString(out);
        assertTrue(content.contains("Game X"));
        assertTrue(content.contains("TC-1"));
    }
}
