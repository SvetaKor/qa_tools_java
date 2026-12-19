package ru.qa.qa_tools.cli;

import ru.qa.qa_tools.build.BuildIntegrityTool;
import ru.qa.qa_tools.core.ToolResult;
import ru.qa.qa_tools.data.DataGeneratorTool;
import ru.qa.qa_tools.logs.LogAnalyzerTool;
import ru.qa.qa_tools.report.ReportBuilderTool;
import ru.qa.qa_tools.runs.RunComparatorTool;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public final class Main {

    private Main() { }

    public static void main(String[] args) {
        if (args.length == 0) { printUsage(); System.exit(1); }
        try {
            int code = switch (args[0]) {
                case "logs"   -> runLogs(args);
                case "data"   -> runData(args);
                case "build"  -> runBuild(args);
                case "runs"   -> runRuns(args);
                case "report" -> runReport(args);
                default -> { System.err.println("Неизвестная команда: " + args[0]); printUsage(); yield 1; }
            };
            System.exit(code);
        } catch (IllegalArgumentException e) {
            System.err.println("Ошибка аргументов: " + e.getMessage());
            System.exit(1);
        }
    }

    private static int runLogs(String[] args) {
        if (args.length < 2) { System.err.println("Использование: logs <path> [--top N]"); return 1; }
        Path file = Path.of(args[1]);
        int top = 10;
        for (int i = 2; i < args.length; i++) {
            if ("--top".equals(args[i]) && i + 1 < args.length) top = Integer.parseInt(args[++i]);
        }
        return emit(new LogAnalyzerTool(file, top).execute());
    }

    private static int runData(String[] args) {
        Path schema = null;
        Path output = Path.of("generated_data/test_data.json");
        int count = 10;
        Long seed = 42L;
        boolean saveToDb = false;
        Long testCaseId = null;

        for (int i = 1; i < args.length; i++) {
            switch (args[i]) {
                case "--schema"       -> schema = Path.of(args[++i]);
                case "--output"       -> output = Path.of(args[++i]);
                case "--count"        -> count = Integer.parseInt(args[++i]);
                case "--seed"         -> seed = Long.parseLong(args[++i]);
                case "--no-seed"      -> seed = null;
                case "--save-to-db"   -> saveToDb = true;
                case "--test-case-id" -> testCaseId = Long.parseLong(args[++i]);
                default -> throw new IllegalArgumentException("неизвестный флаг: " + args[i]);
            }
        }
        return emit(new DataGeneratorTool(schema, output, count, seed, saveToDb, testCaseId).execute());
    }

    private static int runBuild(String[] args) {
        if (args.length < 2) {
            System.err.println("Использование: build <path> --size N --sha256 HEX | build <path> --build-id N [--update-status]");
            return 1;
        }
        Path file = Path.of(args[1]);
        Long size = null;
        String sha = null;
        Long buildId = null;
        boolean updateStatus = false;

        for (int i = 2; i < args.length; i++) {
            switch (args[i]) {
                case "--size"          -> size = Long.parseLong(args[++i]);
                case "--sha256"        -> sha = args[++i];
                case "--build-id"      -> buildId = Long.parseLong(args[++i]);
                case "--update-status" -> updateStatus = true;
                default -> throw new IllegalArgumentException("неизвестный флаг: " + args[i]);
            }
        }
        return emit(new BuildIntegrityTool(file, size, sha, buildId, updateStatus).execute(), 2);
    }

    private static int runRuns(String[] args) {
        Path prev = null;
        Path curr = null;
        Path output = null;
        boolean fromDb = false;
        Long prevBuild = null;
        Long currBuild = null;

        int i = 1;
        while (i < args.length) {
            switch (args[i]) {
                case "--from-db"    -> { fromDb = true; i++; }
                case "--prev-build" -> { prevBuild = Long.parseLong(args[++i]); i++; }
                case "--curr-build" -> { currBuild = Long.parseLong(args[++i]); i++; }
                case "--output"     -> { output = Path.of(args[++i]); i++; }
                default -> {
                    if (prev == null)      { prev = Path.of(args[i]); i++; }
                    else if (curr == null) { curr = Path.of(args[i]); i++; }
                    else throw new IllegalArgumentException("лишний аргумент: " + args[i]);
                }
            }
        }
        return emit(new RunComparatorTool(prev, curr, output, fromDb, prevBuild, currBuild).execute());
    }

    private static int runReport(String[] args) {
        Path runs = null;
        Path defects = null;
        Path output = Path.of("reports/report.json");
        Map<String, Object> metadata = new LinkedHashMap<>();
        boolean fromDb = false;
        Long buildId = null;

        int i = 1;
        while (i < args.length) {
            switch (args[i]) {
                case "--from-db"  -> { fromDb = true; i++; }
                case "--build-id" -> { buildId = Long.parseLong(args[++i]); i++; }
                case "--output"   -> { output = Path.of(args[++i]); i++; }
                case "--project"  -> { metadata.put("project", args[++i]); i++; }
                case "--build"    -> { metadata.put("build", args[++i]); i++; }
                default -> {
                    if (runs == null)         { runs = Path.of(args[i]); i++; }
                    else if (defects == null) { defects = Path.of(args[i]); i++; }
                    else throw new IllegalArgumentException("лишний аргумент: " + args[i]);
                }
            }
        }
        return emit(new ReportBuilderTool(runs, defects, output, metadata, fromDb, buildId).execute());
    }

    private static int emit(ToolResult r) { return emit(r, 1); }

    private static int emit(ToolResult r, int failCode) {
        if (r.isSuccess()) System.out.println(r.getMessage());
        else               System.err.println(r.getMessage());
        return r.isSuccess() ? 0 : failCode;
    }

    private static void printUsage() {
        System.out.println("""
        Инструменты тестирования игр (Java).
        Использование:
          logs   <path> [--top N]
          data   [--schema FILE] [--output FILE] [--count N] [--seed N|--no-seed]
                 [--save-to-db --test-case-id N]
          build  <path> --size N --sha256 HEX
          build  <path> --build-id N [--update-status]
          runs   <prev.json> <curr.json> [--output diff.json]
          runs   --from-db --prev-build N --curr-build M [--output diff.json]
          report <runs.json> <defects.json> [--output FILE] [--project P] [--build N]
          report --from-db --build-id N [--output FILE]
        """);
    }
}
