package ru.qa.qa_tools.db;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@Tag("db")
class RepositoryDbTest {

    @Test
    void saveAndReadTestData() throws Exception {
        Repository repo = new Repository();
        long id = repo.saveTestData(
                List.of(Map.of("username", "tester", "level", 5)),
                1L, null, "JUnit");
        assertTrue(id > 0);
    }

    @Test
    void getBuildById() throws Exception {
        Repository repo = new Repository();
        Repository.BuildRow b = repo.getBuild(1L);
        assertEquals(1L, b.id());
    }
}
