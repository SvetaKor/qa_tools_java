package ru.qa.qa_tools.runs;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import ru.qa.qa_tools.core.AbstractTool;
import ru.qa.qa_tools.core.ToolException;
import ru.qa.qa_tools.core.ToolResult;
import ru.qa.qa_tools.db.Repository;
import ru.qa.qa_tools.model.DiffItem;
import ru.qa.qa_tools.model.TestRunResult;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

public class RunComparatorTool extends AbstractTool {

    private final Path prevPath;
    private final Path currPath;
    private final Path outputPath;
    private final boolean fromDb;
    private final Long prevBuildId;
    private final Long currBuildId;
    private final RunComparator comparator = new MapBasedRunComparator();
    private final JsonRunLoader loader = new JsonRunLoader();
    private final ObjectMapper mapper = new ObjectMapper()
            .enable(SerializationFeature.INDENT_OUTPUT);
    private final Repository repository;

    public RunComparatorTool(Path prev, Path curr, Path output) {
        this(prev, curr, output, false, null, null, new Repository());
    }

    public RunComparatorTool(Path prev, Path curr, Path output,
                             boolean fromDb, Long prevBuildId, Long currBuildId) {
        this(prev, curr, output, fromDb, prevBuildId, currBuildId, new Repository());
    }

    public RunComparatorTool(Path prev, Path curr, Path output,
                             boolean fromDb, Long prevBuildId, Long currBuildId,
                             Repository repository) {
        super("runs");
        this.prevPath = prev;
        this.currPath = curr;
        this.outputPath = output;
        this.fromDb = fromDb;
        this.prevBuildId = prevBuildId;
        this.currBuildId = currBuildId;
        this.repository = repository;
    }

    @Override
    protected void validate() throws ToolException {
        if (fromDb) {
            if (prevBuildId == null || currBuildId == null) {
                throw new ToolException("--from-db требует --prev-build и --curr-build");
            }
            if (repository == null) {
                throw new ToolException("Repository не инициализирован для режима --from-db");
            }
        } else {
            if (prevPath == null || currPath == null) {
                throw new ToolException("Укажите prev и curr или --from-db");
            }
        }
    }

    @Override
    protected ToolResult doExecute() throws Exception {
        List<TestRunResult> prev;
        List<TestRunResult> curr;

        if (fromDb) {
            prev = repository.loadRunResultsByBuild(prevBuildId);
            curr = repository.loadRunResultsByBuild(currBuildId);
        } else {
            prev = loader.load(prevPath);
            curr = loader.load(currPath);
        }

        List<DiffItem> diff = comparator.compare(prev, curr);

        StringBuilder sb = new StringBuilder();
        sb.append("Предыдущий прогон: ").append(prev.size()).append(" тест-кейсов\n");
        sb.append("Текущий прогон:    ").append(curr.size()).append(" тест-кейсов\n");
        sb.append("Расхождений:       ").append(diff.size()).append("\n\n");
        for (DiffItem d : diff) {
            sb.append("  ").append(d.testCaseId()).append(": ")
                    .append(d.prevResult()).append(" -> ")
                    .append(d.currResult()).append("\n");
        }

        if (outputPath != null) {
            saveDiff(diff, outputPath);
            sb.append("\nDiff сохранён: ").append(outputPath);
        }

        return ToolResult.success(sb.toString(), diff);
    }

    private void saveDiff(List<DiffItem> diff, Path out) throws Exception {
        var data = diff.stream().map(d -> {
            var m = new java.util.LinkedHashMap<String, Object>();
            m.put("test_case_id", d.testCaseId());
            m.put("prev_result", d.prevResult().name());
            m.put("curr_result", d.currResult().name());
            return m;
        }).toList();
        if (out.getParent() != null) Files.createDirectories(out.getParent());
        mapper.writeValue(out.toFile(), data);
    }
}
