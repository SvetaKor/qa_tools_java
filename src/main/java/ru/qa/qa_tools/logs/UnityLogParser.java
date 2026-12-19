package ru.qa.qa_tools.logs;

import ru.qa.qa_tools.model.LogEntry;
import ru.qa.qa_tools.model.LogLevel;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class UnityLogParser implements LogParser {

    private static final Pattern TS_PREFIX = Pattern.compile(
            "^\\[\\d{4}-\\d{2}-\\d{2}[ T]\\d{2}:\\d{2}:\\d{2}(?:\\.\\d+)?\\]\\s*");
    private static final Pattern EXCEPTION_PATTERN = Pattern.compile(
            "^([A-Za-z_][A-Za-z0-9_.]*(?:Exception|Error)):\\s*(.*)$");
    private static final Pattern LEVEL_PATTERN = Pattern.compile(
            "^\\[?(ERROR|WARN(?:ING)?|INFO)\\]?:?\\s*(.*)$", Pattern.CASE_INSENSITIVE);

    @Override
    public boolean supports(String line) {
        if (line == null) return false;
        String stripped = TS_PREFIX.matcher(line).replaceFirst("");
        return EXCEPTION_PATTERN.matcher(stripped).matches()
                || LEVEL_PATTERN.matcher(stripped).matches();
    }

    @Override
    public Optional<LogEntry> parseLine(String line) {
        if (line == null) return Optional.empty();
        String stripped = TS_PREFIX.matcher(line).replaceFirst("");

        Matcher exc = EXCEPTION_PATTERN.matcher(stripped);
        if (exc.matches()) {
            return Optional.of(new LogEntry(LogLevel.ERROR, exc.group(1), exc.group(2).trim()));
        }

        Matcher lvl = LEVEL_PATTERN.matcher(stripped);
        if (lvl.matches()) {
            LogLevel level = switch (lvl.group(1).toUpperCase()) {
                case "ERROR" -> LogLevel.ERROR;
                case "WARN", "WARNING" -> LogLevel.WARN;
                default -> LogLevel.INFO;
            };
            String message = lvl.group(2).trim();
            String errorType = message.contains(":")
                    ? message.split(":", 2)[0].trim()
                    : message.substring(0, Math.min(80, message.length()));
            return Optional.of(new LogEntry(level, errorType, message));
        }
        return Optional.empty();
    }
}
