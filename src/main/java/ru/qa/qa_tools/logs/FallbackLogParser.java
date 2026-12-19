package ru.qa.qa_tools.logs;

import ru.qa.qa_tools.model.LogEntry;
import java.util.Optional;

public class FallbackLogParser implements LogParser {

    private final LogParser primary = new UnrealLogParser();
    private final LogParser secondary = new UnityLogParser();

    @Override
    public boolean supports(String line) { return primary.supports(line) || secondary.supports(line); }

    @Override
    public Optional<LogEntry> parseLine(String line) {
        Optional<LogEntry> r = primary.parseLine(line);
        return r.isPresent() ? r : secondary.parseLine(line);
    }
}
