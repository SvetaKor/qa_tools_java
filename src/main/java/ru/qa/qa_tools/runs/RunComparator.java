package ru.qa.qa_tools.runs;

import ru.qa.qa_tools.model.DiffItem;
import ru.qa.qa_tools.model.TestRunResult;
import java.util.List;

public interface RunComparator {
    List<DiffItem> compare(List<TestRunResult> prev, List<TestRunResult> curr);
}
