package ru.qa.qa_tools.model;

import java.util.LinkedHashMap;
import java.util.Map;

public record TestReport(
        String generatedAt,
        Map<String, Object> metadata,
        Map<String, Object> summary,
        Map<String, Object> defects,
        Map<String, Object> details
) {
    public Map<String, Object> toMap() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("generated_at", generatedAt);
        m.put("metadata", metadata);
        m.put("summary", summary);
        m.put("defects", defects);
        m.put("details", details);
        return m;
    }

    public Map<String, Object> getSummary()  { return summary; }
    public Map<String, Object> getDefects()  { return defects; }
}
