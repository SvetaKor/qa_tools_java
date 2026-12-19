package ru.qa.qa_tools.data;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import ru.qa.qa_tools.core.ToolResult;
import ru.qa.qa_tools.model.TestDataRecord;
import ru.qa.qa_tools.support.FakeRepository;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DataGeneratorTest {

    @Test
    void deterministicWithSameSeed() {
        Schema s = Schema.defaultPlayerSchema();
        TestDataGenerator g = new SchemaBasedTestDataGenerator();
        List<TestDataRecord> a = g.generate(s, 5, 42L);
        List<TestDataRecord> b = g.generate(s, 5, 42L);
        assertEquals(a, b);
    }

    @Test
    void differentSeedDiffers() {
        Schema s = Schema.defaultPlayerSchema();
        TestDataGenerator g = new SchemaBasedTestDataGenerator();
        List<TestDataRecord> a = g.generate(s, 5, 1L);
        List<TestDataRecord> b = g.generate(s, 5, 2L);
        assertNotEquals(a, b);
    }

    @Test
    void countAndTypes() {
        Schema s = Schema.defaultPlayerSchema();
        List<TestDataRecord> records = new SchemaBasedTestDataGenerator().generate(s, 20, 1L);
        assertEquals(20, records.size());
        for (TestDataRecord r : records) {
            assertTrue(r.fields().get("player_id").toString().contains("-"));
            assertTrue(r.fields().get("is_active") instanceof Boolean);
            int level = (int) r.fields().get("level");
            assertTrue(level >= 1 && level <= 100);
        }
    }

    @Test
    void zeroCountGivesEmptyList() {
        List<TestDataRecord> records =
                new SchemaBasedTestDataGenerator().generate(Schema.defaultPlayerSchema(), 0, 0L);
        assertTrue(records.isEmpty());
    }

    @Test
    void toolWritesJsonFile(@TempDir Path dir) throws Exception {
        Path out = dir.resolve("nested/data.json");
        ToolResult r = new DataGeneratorTool(null, out, 3, 42L).execute();
        assertTrue(r.isSuccess());
        assertTrue(Files.exists(out));
        assertTrue(Files.readString(out).contains("player_id"));
    }

    @Test
    void toolRejectsNegativeCount(@TempDir Path dir) {
        ToolResult r = new DataGeneratorTool(null, dir.resolve("x.json"), -1, 1L).execute();
        assertFalse(r.isSuccess());
        assertTrue(r.getMessage().contains("неотрицательным"));
    }

    @Test
    void toolRejectsMissingSchemaFile(@TempDir Path dir) {
        ToolResult r = new DataGeneratorTool(dir.resolve("no.json"), dir.resolve("out.json"), 1, 1L).execute();
        assertFalse(r.isSuccess());
        assertTrue(r.getMessage().contains("не найден"));
    }

    @Test
    void saveToDbRequiresTestCaseId(@TempDir Path dir) {
        ToolResult r = new DataGeneratorTool(null, dir.resolve("out.json"), 1, 1L,
                true, null, new FakeRepository()).execute();
        assertFalse(r.isSuccess());
        assertTrue(r.getMessage().contains("--test-case-id"));
    }

    @Test
    void saveToDbCallsRepository(@TempDir Path dir) {
        FakeRepository repo = new FakeRepository();
        ToolResult r = new DataGeneratorTool(null, dir.resolve("out.json"), 2, 42L,
                true, 7L, repo).execute();
        assertTrue(r.isSuccess());
        assertEquals(1, repo.savedTestData.size());
        assertEquals(7L, repo.savedTestData.get(0)[1]);
        assertTrue(r.getMessage().contains("Сохранено в test_data"));
    }
}
