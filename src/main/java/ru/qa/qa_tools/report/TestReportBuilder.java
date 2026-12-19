package ru.qa.qa_tools.report;

import ru.qa.qa_tools.model.Defect;
import ru.qa.qa_tools.model.Priority;
import ru.qa.qa_tools.model.TestReport;
import ru.qa.qa_tools.model.TestResultStatus;
import ru.qa.qa_tools.model.TestRunResult;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class TestReportBuilder {

    private Map<String, Object> metadata = new LinkedHashMap<>();
    private List<TestRunResult> runs = List.of();
    private List<Defect> defects = List.of();

    public TestReportBuilder setMetadata(Map<String, Object> metadata) {
        this.metadata = (metadata == null) ? new LinkedHashMap<>() : metadata;
        return this;
    }

    public TestReportBuilder setRuns(List<TestRunResult> runs) {
        this.runs = (runs == null) ? List.of() : runs;
        return this;
    }

    public TestReportBuilder setDefects(List<Defect> defects) {
        this.defects = (defects == null) ? List.of() : defects;
        return this;
    }

    public TestReport build() {
        return new TestReport(
                Instant.now().toString(),
                metadata,
                buildSummary(),
                buildDefects(),
                buildDetails()
        );
    }

    private Map<String, Object> buildSummary() {
        Map<String, Integer> byResult = new LinkedHashMap<>();
        byResult.put("passed", 0);
        byResult.put("failed", 0);
        byResult.put("blocked", 0);
        byResult.put("skipped", 0);
        byResult.put("other", 0);

        for (TestRunResult r : runs) {
            String key = switch (r.result()) {
                case PASSED  -> "passed";
                case FAILED  -> "failed";
                case BLOCKED -> "blocked";
                case SKIPPED -> "skipped";
                case OTHER   -> "other";
            };
            byResult.merge(key, 1, Integer::sum);
        }

        int passed = byResult.get("passed");
        int denominator = passed + byResult.get("failed") + byResult.get("blocked");
        double passRate = (denominator == 0)
                ? 0.0
                : Math.round(passed * 10000.0 / denominator) / 100.0;

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("total_test_runs", runs.size());
        summary.put("by_result", byResult);
        summary.put("pass_rate_percent", passRate);
        return summary;
    }

    private Map<String, Object> buildDefects() {
        Map<String, Integer> byPriority = new LinkedHashMap<>();
        byPriority.put("Critical", 0);
        byPriority.put("High", 0);
        byPriority.put("Medium", 0);
        byPriority.put("Low", 0);
        byPriority.put("Unknown", 0);

        for (Defect d : defects) {
            String key = switch (d.priority()) {
                case CRITICAL -> "Critical";
                case HIGH     -> "High";
                case MEDIUM   -> "Medium";
                case LOW      -> "Low";
                case UNKNOWN  -> "Unknown";
            };
            byPriority.merge(key, 1, Integer::sum);
        }

        int total = byPriority.values().stream().mapToInt(Integer::intValue).sum();
        Map<String, Object> defectsPart = new LinkedHashMap<>();
        defectsPart.put("total", total);
        defectsPart.put("by_priority", byPriority);
        return defectsPart;
    }

    private Map<String, Object> buildDetails() {
        List<String> failed = runs.stream()
                .filter(r -> r.result() == TestResultStatus.FAILED)
                .map(TestRunResult::testCaseId).toList();

        List<String> highPriority = defects.stream()
                .filter(d -> d.priority() == Priority.CRITICAL || d.priority() == Priority.HIGH)
                .map(Defect::bugId).toList();

        Map<String, Object> details = new LinkedHashMap<>();
        details.put("failed_test_cases", failed);
        details.put("high_priority_defects", highPriority);
        return details;
    }
}
