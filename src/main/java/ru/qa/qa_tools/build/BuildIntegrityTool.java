package ru.qa.qa_tools.build;

import ru.qa.qa_tools.core.AbstractTool;
import ru.qa.qa_tools.core.ToolException;
import ru.qa.qa_tools.core.ToolResult;
import ru.qa.qa_tools.db.Repository;
import ru.qa.qa_tools.model.BuildIntegrityResult;

import java.nio.file.Path;

public class BuildIntegrityTool extends AbstractTool {

    private final Path file;
    private final Long expectedSize;
    private final String expectedSha256;
    private final Long buildId;
    private final boolean updateStatus;
    private final BuildIntegrityChecker checker;
    private final Repository repository;

    public BuildIntegrityTool(Path file, Long expectedSize, String expectedSha256) {
        this(file, expectedSize, expectedSha256, null, false, null);
    }

    public BuildIntegrityTool(Path file, Long expectedSize, String expectedSha256,
                              Long buildId, boolean updateStatus) {
        this(file, expectedSize, expectedSha256, buildId, updateStatus,
                buildId != null ? new Repository() : null);
    }

    public BuildIntegrityTool(Path file, Long expectedSize, String expectedSha256,
                              Long buildId, boolean updateStatus, Repository repository) {
        super("build");
        this.file = file;
        this.expectedSize = expectedSize;
        this.expectedSha256 = expectedSha256;
        this.buildId = buildId;
        this.updateStatus = updateStatus;
        this.checker = new Sha256BuildIntegrityChecker();
        this.repository = repository;
    }

    @Override
    protected void validate() throws ToolException {
        if (buildId == null) {
            if (expectedSize == null || expectedSize < 0) {
                throw new ToolException("Размер файла должен быть неотрицательным");
            }
            if (expectedSha256 == null || expectedSha256.isBlank()) {
                throw new ToolException("Ожидаемая SHA-256 не задана");
            }
        } else if (repository == null) {
            throw new ToolException("Repository не инициализирован для режима --build-id");
        }
    }

    @Override
    protected ToolResult doExecute() throws Exception {
        long size;
        String sha;
        if (buildId != null) {
            Repository.BuildRow row = repository.getBuild(buildId);
            size = row.sizeBytes();
            sha = row.checksum();
        } else {
            size = expectedSize;
            sha = expectedSha256;
        }

        BuildIntegrityResult result = checker.check(file, size, sha);
        String status = result.ok() ? "OK" : "FAIL";
        String message = "[" + status + "] " + result.reason();

        if (buildId != null && updateStatus) {
            String newStatus = result.ok() ? "VERIFIED" : "CORRUPTED";
            repository.updateBuildStatus(buildId, newStatus);
            message += "\nСтатус build id=" + buildId + " обновлён: " + newStatus;
        }

        return result.ok()
                ? ToolResult.success(message, result)
                : ToolResult.failure(message);
    }
}
