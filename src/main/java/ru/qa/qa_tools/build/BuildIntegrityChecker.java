package ru.qa.qa_tools.build;

import ru.qa.qa_tools.model.BuildIntegrityResult;
import java.nio.file.Path;

public interface BuildIntegrityChecker {
    BuildIntegrityResult check(Path file, long expectedSize, String expectedSha256);
}
