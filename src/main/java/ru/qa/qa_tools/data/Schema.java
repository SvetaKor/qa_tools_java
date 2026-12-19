package ru.qa.qa_tools.data;

import java.util.LinkedHashMap;
import java.util.Map;

public final class Schema {

    private final Map<String, FieldSpec> fields;

    private Schema(Map<String, FieldSpec> fields) { this.fields = fields; }

    public Map<String, FieldSpec> fields() { return fields; }

    public static Schema fromMap(Map<String, Object> raw) {
        Map<String, FieldSpec> fields = new LinkedHashMap<>();
        raw.forEach((name, specRaw) -> {
            if (specRaw instanceof Map<?, ?> m) {
                @SuppressWarnings("unchecked")
                Map<String, Object> casted = (Map<String, Object>) m;
                fields.put(name, new FieldSpec(casted));
            }
        });
        return new Schema(fields);
    }

    public static Schema defaultPlayerSchema() {
        Map<String, Object> raw = new LinkedHashMap<>();
        raw.put("player_id", Map.of("type", "uuid"));
        raw.put("username",  Map.of("type", "string", "min_len", 5, "max_len", 15));
        raw.put("level",     Map.of("type", "integer", "min", 1, "max", 100));
        raw.put("is_active", Map.of("type", "boolean"));
        raw.put("score",     Map.of("type", "integer", "min", 0, "max", 99999));
        return fromMap(raw);
    }
}
