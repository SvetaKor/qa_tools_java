package ru.qa.qa_tools.core;

public class ToolException extends Exception {
    public ToolException(String message) { super(message); }
    public ToolException(String message, Throwable cause) { super(message, cause); }
}
