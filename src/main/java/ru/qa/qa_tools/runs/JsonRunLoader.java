package ru.qa.qa_tools.runs;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import ru.qa.qa_tools.model.TestResultStatus;
import ru.qa.qa_tools.model.TestRunResult;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class JsonRunLoader {

    private final ObjectMapper mapper = new ObjectMapper();

    public List<TestRunResult> load(Path path) throws IOException {
        JsonNode root = mapper.readTree(path.toFile());
        if (!root.isArray()) throw new IOException("Ожидался JSON-массив, получено: " + root.getNodeType());

        List<TestRunResult> results = new ArrayList<>();
        for (int i = 0; i < root.size(); i++) {
            JsonNode item = root.get(i);
            if (!item.isObject()) throw new IOException("Элемент #" + i + " не является объектом");
            JsonNode id = item.get("test_case_id");
            JsonNode res = item.get("result");
            if (id == null || res == null) {
                throw new IOException("Элемент #" + i + ": нужны поля 'test_case_id' и 'result'");
            }
            results.add(new TestRunResult(id.asText(), parseStatus(res.asText())));
        }
        return results;
    }

    public static TestResultStatus parseStatus(String raw) {
        if (raw == null || raw.isBlank()) return TestResultStatus.OTHER;
        return switch (raw.trim().toUpperCase()) {
            case "PASSED"  -> TestResultStatus.PASSED;
            case "FAILED"  -> TestResultStatus.FAILED;
            case "BLOCKED" -> TestResultStatus.BLOCKED;
            case "SKIPPED" -> TestResultStatus.SKIPPED;
            default        -> TestResultStatus.OTHER;
        };
    }
}
