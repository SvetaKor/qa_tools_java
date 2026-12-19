package ru.qa.qa_tools.data;

import ru.qa.qa_tools.model.TestDataRecord;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class SchemaBasedTestDataGenerator implements TestDataGenerator {

    private static final String ALPHABET =
            "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";

    @Override
    public List<TestDataRecord> generate(Schema schema, int count, Long seed) {
        Random rng = (seed != null) ? new Random(seed) : new Random();
        List<TestDataRecord> records = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            Map<String, Object> fields = new LinkedHashMap<>();
            for (var e : schema.fields().entrySet()) {
                fields.put(e.getKey(), generateField(rng, e.getValue()));
            }
            records.add(new TestDataRecord(fields));
        }
        return records;
    }

    private Object generateField(Random rng, FieldSpec spec) {
        return switch (spec.type()) {
            case "string" -> {
                int min = spec.intParam("min_len", 5);
                int max = spec.intParam("max_len", 20);
                yield randomString(rng, min + rng.nextInt(Math.max(1, max - min + 1)));
            }
            case "integer" -> {
                int min = spec.intParam("min", 0);
                int max = spec.intParam("max", 100);
                yield min + rng.nextInt(Math.max(1, max - min + 1));
            }
            case "boolean" -> rng.nextBoolean();
            case "uuid" -> randomString(rng, 8) + "-" + randomString(rng, 4) + "-"
                    + randomString(rng, 4) + "-" + randomString(rng, 4) + "-" + randomString(rng, 12);
            default -> randomString(rng, 10);
        };
    }

    private String randomString(Random rng, int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) sb.append(ALPHABET.charAt(rng.nextInt(ALPHABET.length())));
        return sb.toString();
    }
}
