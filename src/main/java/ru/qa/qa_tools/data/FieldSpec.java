package ru.qa.qa_tools.data;

import java.util.Map;

public final class FieldSpec {
    private final String type;
    private final Map<String, Object> raw;

    public FieldSpec(Map<String, Object> raw) {
        this.raw = raw;
        Object t = raw.get("type");
        this.type = (t == null) ? "string" : t.toString();
    }

    public String type() { return type; }

    public int intParam(String key, int defaultValue) {
        Object v = raw.get(key);
        if (v == null) return defaultValue;
        if (v instanceof Number n) return n.intValue();
        try { return Integer.parseInt(v.toString()); } catch (NumberFormatException e) { return defaultValue; }
    }
}
