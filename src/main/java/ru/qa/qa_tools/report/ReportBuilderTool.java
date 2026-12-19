package ru.qa.qa_tools.report;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import ru.qa.qa_tools.core.AbstractTool;
import ru.qa.qa_tools.core.ToolException;
import ru.qa.qa_tools.core.ToolResult;
import ru.qa.qa_tools.db.Repository;
import ru.qa.qa_tools.model.Defect;
import ru.qa.qa_tools.model.TestReport;
import ru.qa.qa_tools.model.TestRunResult;
import ru.qa.qa_tools.runs.JsonRunLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class ReportBuilderTool extends AbstractTool {

    private final Path runsPath;
    private final Path defectsPath;
    private final Path outputPath;
    private final Map<String, Object> metadata;
    private final boolean fromDb;
    private final Long buildId;
    private final ObjectMapper mapper = new ObjectMapper()
            .enable(SerializationFeature.INDENT_OUTPUT);
    private final Repository repository;

    public ReportBuilderTool(Path runs, Path defects, Path output,
                             Map<String, Object> metadata) {
        this(runs, defects, output, metadata, false, null, new Repository());
    }

    public ReportBuilderTool(Path runs, Path defects, Path output,
                             Map<String, Object> metadata,
                             boolean fromDb, Long buildId) {
        this(runs, defects, output, metadata, fromDb, buildId, new Repository());
    }

    public ReportBuilderTool(Path runs, Path defects, Path output,
                             Map<String, Object> metadata,
                             boolean fromDb, Long buildId,
                             Repository repository) {
        super("report");
        this.runsPath = runs;
        this.defectsPath = defects;
        this.outputPath = output;
        this.metadata = (metadata != null) ? metadata : new LinkedHashMap<>();
        this.fromDb = fromDb;
        this.buildId = buildId;
        this.repository = repository;
    }

    @Override
    protected void validate() throws ToolException {
        if (fromDb) {
            if (buildId == null) {
                throw new ToolException("--from-db требует --build-id");
            }
            if (repository == null) {
                throw new ToolException("Repository не инициализирован для режима --from-db");
            }
        } else {
            if (runsPath == null || defectsPath == null) {
                throw new ToolException("Укажите runs и defects или --from-db");
            }
        }
    }

    @Override
    protected ToolResult doExecute() throws Exception {
        List<TestRunResult> runs;
        List<Defect> defects;
        Map<String, Object> effective = new LinkedHashMap<>(metadata);

        if (fromDb) {
            // используем внедрённый repository
            Repository.BuildWithProject b = repository.getBuildWithProject(buildId);
            runs = repository.loadRunResultsByBuild(buildId);
            defects = repository.loadDefectsForBuild(buildId);
            effective.put("project", b.projectName());
            effective.put("build", b.version() + " (#" + b.buildNumber() + ")");
        } else {
            runs = loadRuns(runsPath);
            defects = loadDefects(defectsPath);
        }

        ReportBuilder builder = new DefaultReportBuilder();
        TestReport report = builder.build(runs, defects, effective);

        if (outputPath.getParent() != null) Files.createDirectories(outputPath.getParent());
        mapper.writeValue(outputPath.toFile(), report.toMap());

        var summary = report.getSummary();
        var defectSummary = report.getDefects();
        StringBuilder sb = new StringBuilder();
        sb.append("Отчёт сохранён: ").append(outputPath).append("\n");
        sb.append("  Прогонов:          ").append(summary.get("total_test_runs")).append("\n");
        sb.append("  Pass rate:         ").append(summary.get("pass_rate_percent")).append("%\n");
        sb.append("  Дефектов:          ").append(defectSummary.get("total")).append("\n");
        @SuppressWarnings("unchecked")
        Map<String, Integer> byPriority = (Map<String, Integer>) defectSummary.get("by_priority");
        for (var e : byPriority.entrySet()) {
            if (e.getValue() != null && e.getValue() > 0) {
                sb.append("    ").append(e.getKey()).append(": ").append(e.getValue()).append("\n");
            }
        }
        return ToolResult.success(sb.toString(), report);
    }

    private List<TestRunResult> loadRuns(Path path) throws Exception {
        JsonNode root = mapper.readTree(path.toFile());
        if (!root.isArray()) throw new IllegalArgumentException(path + ": ожидался JSON-массив");
        List<TestRunResult> result = new ArrayList<>();
        for (JsonNode n : root) {
            String id = n.path("test_case_id").asText(null);
            String res = n.path("result").asText(null);
            if (id == null || res == null) {
                throw new IllegalArgumentException("Нужны поля test_case_id и result");
            }
            result.add(new TestRunResult(id, JsonRunLoader.parseStatus(res)));
        }
        return result;
    }

    private List<Defect> loadDefects(Path path) throws Exception {
        JsonNode root = mapper.readTree(path.toFile());
        if (!root.isArray()) throw new IllegalArgumentException(path + ": ожидался JSON-массив");
        List<Defect> result = new ArrayList<>();
        for (JsonNode n : root) {
            String id = n.path("bug_id").asText(null);
            String prio = n.path("priority").asText(null);
            if (id == null) throw new IllegalArgumentException("Нужно поле bug_id");
            result.add(new Defect(id, Repository.parsePriority(prio)));
        }
        return result;
    }
}
