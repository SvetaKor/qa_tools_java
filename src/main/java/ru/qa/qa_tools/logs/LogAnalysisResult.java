package ru.qa.qa_tools.logs;

import java.util.List;
import java.util.Map;

public record LogAnalysisResult(Map<String, List<String>> errorsByType, int totalErrors) {
    public int uniqueErrorTypes() { return errorsByType.size(); }
}
