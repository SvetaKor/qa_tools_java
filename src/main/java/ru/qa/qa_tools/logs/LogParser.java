package ru.qa.qa_tools.logs;

import ru.qa.qa_tools.model.LogEntry;
import java.util.Optional;

public interface LogParser {
    boolean supports(String line);
    Optional<LogEntry> parseLine(String line);
}
