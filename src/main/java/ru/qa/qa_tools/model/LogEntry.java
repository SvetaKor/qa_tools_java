package ru.qa.qa_tools.model;

public record LogEntry(LogLevel level, String errorType, String message) { }
