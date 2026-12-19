package ru.qa.qa_tools.logs;

import ru.qa.qa_tools.model.EngineType;
import ru.qa.qa_tools.model.LogEntry;
import ru.qa.qa_tools.model.LogLevel;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class LogAnalysisService {

    private final LogParserFactory factory;

    public LogAnalysisService(LogParserFactory factory) { this.factory = factory; }

    public LogAnalysisResult analyze(Path file) throws IOException {
        if (!Files.exists(file)) throw new IOException("Файл лога не найден: " + file);

        EngineType engine = factory.detectEngine(file);
        LogParser parser = factory.create(engine);

        Map<String, List<String>> errorsByType = new LinkedHashMap<>();
        int totalErrors = 0;

        try (BufferedReader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            String raw;
            while ((raw = reader.readLine()) != null) {
                if (raw.isBlank()) continue;
                Optional<LogEntry> parsed = parser.parseLine(raw);
                if (parsed.isEmpty()) continue;
                LogEntry entry = parsed.get();
                if (entry.level() != LogLevel.ERROR) continue;
                String key = (entry.errorType() == null || entry.errorType().isBlank())
                        ? "unknown" : entry.errorType();
                errorsByType.computeIfAbsent(key, k -> new ArrayList<>()).add(entry.message());
                totalErrors++;
            }
        }
        return new LogAnalysisResult(errorsByType, totalErrors);
    }
}
