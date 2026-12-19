package ru.qa.qa_tools.logs;

import ru.qa.qa_tools.core.AbstractTool;
import ru.qa.qa_tools.core.ToolResult;

import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public class LogAnalyzerTool extends AbstractTool {

    private final Path logFile;
    private final int topLimit;

    public LogAnalyzerTool(Path logFile, int topLimit) {
        super("logs");
        this.logFile = logFile;
        this.topLimit = topLimit;
    }

    @Override
    protected ToolResult doExecute() throws Exception {
        LogAnalysisResult result =
                new LogAnalysisService(new LogParserFactory()).analyze(logFile);

        StringBuilder sb = new StringBuilder();
        sb.append("Файл: ").append(logFile).append('\n');
        sb.append("Всего ошибок: ").append(result.totalErrors()).append('\n');
        sb.append("Уникальных типов: ").append(result.uniqueErrorTypes()).append('\n');

        result.errorsByType().entrySet().stream()
                .sorted(Comparator.comparingInt((Map.Entry<String, List<String>> e) -> e.getValue().size()).reversed())
                .limit(topLimit)
                .forEach(e -> {
                    sb.append("  ").append(e.getKey()).append(": ").append(e.getValue().size()).append('\n');
                    List<String> messages = e.getValue();
                    messages.stream().limit(3).forEach(m -> sb.append("    - ")
                            .append(m.length() > 100 ? m.substring(0, 100) : m).append('\n'));
                    if (messages.size() > 3) sb.append("    ... и ещё ").append(messages.size() - 3).append('\n');
                });

        return ToolResult.success(sb.toString().stripTrailing(), result);
    }
}
