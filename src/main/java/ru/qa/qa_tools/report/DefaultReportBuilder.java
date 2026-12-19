package ru.qa.qa_tools.report;

import ru.qa.qa_tools.model.Defect;
import ru.qa.qa_tools.model.TestReport;
import ru.qa.qa_tools.model.TestRunResult;

import java.util.List;
import java.util.Map;

public class DefaultReportBuilder implements ReportBuilder {

    @Override
    public TestReport build(List<TestRunResult> runs, List<Defect> defects, Map<String, Object> metadata) {
        return new TestReportBuilder()
                .setRuns(runs)
                .setDefects(defects)
                .setMetadata(metadata)
                .build();
    }
}
