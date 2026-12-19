package ru.qa.qa_tools.logs;

import ru.qa.qa_tools.model.LogEntry;
import ru.qa.qa_tools.model.LogLevel;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class UnrealLogParser implements LogParser {

    private static final Pattern UE_LINE_PATTERN = Pattern.compile(
            "^\\[\\d{4}\\.\\d{2}\\.\\d{2}-\\d{2}\\.\\d{2}\\.\\d{2}:\\d{3}\\]"
                    + "\\[\\s*\\d+\\]"
                    + "(Log[A-Za-z0-9_]+):\\s*"
                    + "(Fatal|Error|Warning|Display|Log|Verbose|VeryVerbose):\\s*"
                    + "(.*)$");

    private static final Map<String, LogLevel> VERBOSITY_TO_LEVEL = Map.of(
            "Fatal", LogLevel.ERROR,
            "Error", LogLevel.ERROR,
            "Warning", LogLevel.WARN,
            "Display", LogLevel.INFO,
            "Log", LogLevel.INFO,
            "Verbose", LogLevel.INFO,
            "VeryVerbose", LogLevel.INFO);

    @Override
    public boolean supports(String line) {
        return line != null && UE_LINE_PATTERN.matcher(line).matches();
    }

    @Override
    public Optional<LogEntry> parseLine(String line) {
        if (line == null) return Optional.empty();
        Matcher m = UE_LINE_PATTERN.matcher(line);
        if (!m.matches()) return Optional.empty();
        LogLevel level = VERBOSITY_TO_LEVEL.getOrDefault(m.group(2), LogLevel.INFO);
        return Optional.of(new LogEntry(level, m.group(1), m.group(3).trim()));
    }
}
