package ru.qa.qa_tools.data;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import ru.qa.qa_tools.core.AbstractTool;
import ru.qa.qa_tools.core.ToolException;
import ru.qa.qa_tools.core.ToolResult;
import ru.qa.qa_tools.db.Repository;
import ru.qa.qa_tools.model.TestDataRecord;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

public class DataGeneratorTool extends AbstractTool {

    private final Path schemaPath;
    private final Path outputPath;
    private final int count;
    private final Long seed;
    private final boolean saveToDb;
    private final Long testCaseId;
    private final ObjectMapper mapper = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);
    private final Repository repository;

    public DataGeneratorTool(Path schemaPath, Path outputPath, int count, Long seed) {
        this(schemaPath, outputPath, count, seed, false, null, null);
    }

    public DataGeneratorTool(Path schemaPath, Path outputPath, int count, Long seed,
                             boolean saveToDb, Long testCaseId) {
        this(schemaPath, outputPath, count, seed, saveToDb, testCaseId, new Repository());
    }

    public DataGeneratorTool(Path schemaPath, Path outputPath, int count, Long seed,
                             boolean saveToDb, Long testCaseId, Repository repository) {
        super("data");
        this.schemaPath = schemaPath;
        this.outputPath = outputPath;
        this.count = count;
        this.seed = seed;
        this.saveToDb = saveToDb;
        this.testCaseId = testCaseId;
        this.repository = repository;
    }

    @Override
    protected void validate() throws ToolException {
        if (count < 0) throw new ToolException("Количество записей должно быть неотрицательным");
        if (schemaPath != null && !Files.exists(schemaPath)) {
            throw new ToolException("Файл схемы не найден: " + schemaPath);
        }
        if (saveToDb && testCaseId == null) {
            throw new ToolException("--save-to-db требует --test-case-id");
        }
        if (saveToDb && repository == null) {
            throw new ToolException("Repository не инициализирован для режима --save-to-db");
        }
    }

    @Override
    protected ToolResult doExecute() throws Exception {
        Schema schema = (schemaPath != null) ? loadSchema(schemaPath) : Schema.defaultPlayerSchema();
        TestDataGenerator generator = new SchemaBasedTestDataGenerator();
        List<TestDataRecord> records = generator.generate(schema, count, seed);

        if (outputPath.getParent() != null) Files.createDirectories(outputPath.getParent());
        List<Map<String, Object>> payload = records.stream().map(TestDataRecord::fields).toList();
        mapper.writeValue(outputPath.toFile(), payload);

        String message = "Сгенерировано " + records.size() + " записей и сохранено в " + outputPath;

        if (saveToDb) {
            long id = repository.saveTestData(payload, testCaseId, null, "DataGeneratorTool");
            message += "\nСохранено в test_data: id=" + id
                    + ", test_case_id=" + testCaseId;
        }

        return ToolResult.success(message, payload);
    }

    private Schema loadSchema(Path path) throws Exception {
        Map<String, Object> raw = mapper.readValue(path.toFile(), new TypeReference<>() {});
        return Schema.fromMap(raw);
    }
}
