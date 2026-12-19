package ru.qa.qa_tools.runs;

import ru.qa.qa_tools.model.DiffItem;
import ru.qa.qa_tools.model.TestRunResult;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MapBasedRunComparator implements RunComparator {

    @Override
    public List<DiffItem> compare(List<TestRunResult> prev, List<TestRunResult> curr) {
        Map<String, TestRunResult> prevMap = new HashMap<>();
        for (TestRunResult r : prev) {
            if (prevMap.containsKey(r.testCaseId())) {
                System.err.println("Внимание: дубликат test_case_id=" + r.testCaseId()
                        + " в prev, используется первое значение");
                continue;
            }
            prevMap.put(r.testCaseId(), r);
        }

        List<DiffItem> diff = new ArrayList<>();
        for (TestRunResult c : curr) {
            TestRunResult p = prevMap.get(c.testCaseId());
            if (p == null) continue;
            if (p.result() == c.result()) continue;
            diff.add(new DiffItem(c.testCaseId(), p.result(), c.result()));
        }
        return diff;
    }
}
