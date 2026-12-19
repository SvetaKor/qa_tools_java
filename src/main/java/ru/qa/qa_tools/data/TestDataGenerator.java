package ru.qa.qa_tools.data;

import ru.qa.qa_tools.model.TestDataRecord;
import java.util.List;

public interface TestDataGenerator {
    List<TestDataRecord> generate(Schema schema, int count, Long seed);
}
