package ru.qa.qa_tools.logs;

import ru.qa.qa_tools.model.EngineType;
import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public class LogParserFactory {

    private final LogParser unity = new UnityLogParser();
    private final LogParser unreal = new UnrealLogParser();
    private final LogParser fallback = new FallbackLogParser();

    public EngineType detectEngine(Path path) throws IOException {
        int unrealScore = 0, unityScore = 0, count = 0;
        try (BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            String line;
            while ((line = reader.readLine()) != null && count < 100) {
                count++;
                if (unreal.supports(line)) unrealScore++;
                if (unity.supports(line)
                        || line.contains("Initialize engine version")
                        || line.contains("Mono path[")) {
                    unityScore++;
                }
            }
        }
        if (unrealScore > unityScore) return EngineType.UNREAL;
        if (unityScore > 0) return EngineType.UNITY;
        return EngineType.UNKNOWN;
    }

    public LogParser create(EngineType engine) {
        return switch (engine) {
            case UNREAL -> unreal;
            case UNITY -> unity;
            case UNKNOWN -> fallback;
        };
    }
}
