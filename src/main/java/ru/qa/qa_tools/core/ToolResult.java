package ru.qa.qa_tools.core;

public final class ToolResult {
    private final boolean success;
    private final String message;
    private final Object payload;

    private ToolResult(boolean success, String message, Object payload) {
        this.success = success;
        this.message = message;
        this.payload = payload;
    }

    public static ToolResult success(String message) { return new ToolResult(true, message, null); }
    public static ToolResult success(String message, Object payload) { return new ToolResult(true, message, payload); }
    public static ToolResult failure(String message) { return new ToolResult(false, message, null); }

    public boolean isSuccess() { return success; }
    public String getMessage() { return message; }
    public Object getPayload() { return payload; }
}
