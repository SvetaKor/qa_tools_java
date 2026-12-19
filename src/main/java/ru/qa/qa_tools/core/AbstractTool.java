package ru.qa.qa_tools.core;

public abstract class AbstractTool implements Tool {

    protected final String name;

    protected AbstractTool(String name) { this.name = name; }

    @Override
    public final ToolResult execute() {
        try {
            validate();
            return doExecute();
        } catch (ToolException e) {
            return ToolResult.failure(e.getMessage());
        } catch (Exception e) {
            return ToolResult.failure("Непредвиденная ошибка (" + name + "): " + e.getMessage());
        }
    }

    protected void validate() throws ToolException { /* по умолчанию без проверок */ }

    protected abstract ToolResult doExecute() throws Exception;

    public String getName() { return name; }
}
