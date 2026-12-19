package ru.qa.qa_tools.build;

import ru.qa.qa_tools.model.BuildIntegrityResult;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class Sha256BuildIntegrityChecker implements BuildIntegrityChecker {

    @Override
    public BuildIntegrityResult check(Path file, long expectedSize, String expectedSha256) {
        if (!Files.exists(file))           return new BuildIntegrityResult(false, "файл не найден: " + file);
        if (!Files.isRegularFile(file))    return new BuildIntegrityResult(false, "путь не является файлом: " + file);

        long actualSize;
        try { actualSize = Files.size(file); }
        catch (IOException e) { return new BuildIntegrityResult(false, "ошибка чтения размера: " + e.getMessage()); }

        if (actualSize != expectedSize) {
            return new BuildIntegrityResult(false,
                    "неверный размер: ожидалось " + expectedSize + " байт, получено " + actualSize + " байт");
        }

        String actualHash;
        try { actualHash = HashUtils.sha256(file); }
        catch (IOException e) { return new BuildIntegrityResult(false, "ошибка чтения файла: " + e.getMessage()); }

        String expectedNormalized = (expectedSha256 == null) ? "" : expectedSha256.trim().toLowerCase();
        if (!actualHash.equals(expectedNormalized)) {
            return new BuildIntegrityResult(false,
                    "неверная контрольная сумма: ожидалось " + expectedNormalized + ", получено " + actualHash);
        }
        return new BuildIntegrityResult(true, "проверка целостности пройдена");
    }
}
