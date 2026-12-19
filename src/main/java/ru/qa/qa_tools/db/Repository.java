package ru.qa.qa_tools.db;

import com.fasterxml.jackson.databind.ObjectMapper;
import ru.qa.qa_tools.model.Defect;
import ru.qa.qa_tools.model.Priority;
import ru.qa.qa_tools.model.TestRunResult;
import ru.qa.qa_tools.runs.JsonRunLoader;

import java.sql.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class Repository {

    private final String url;
    private final ObjectMapper mapper = new ObjectMapper();

    public Repository() {
        this.url = DbConfig.getJdbcUrl();
    }

    public Repository(String url) {
        this.url = url;
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(url);
    }

    // ---------------------------------------------------------------------
    // test_data
    // ---------------------------------------------------------------------

    public long saveTestData(List<Map<String, Object>> records,
                             long testCaseId,
                             String name,
                             String generatorName) throws Exception {
        String payloadJson = mapper.writeValueAsString(records);
        String finalName = (name != null && !name.isBlank())
                ? name
                : "generated_" + LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));

        String sql = """
                INSERT INTO test_data
                    (test_case_id, name, data_type, format, payload,
                     source_type, is_generated, generator_name)
                VALUES (?, ?, 'JSON', 'json', ?::jsonb, 'GENERATED', TRUE, ?)
                RETURNING id
                """;
        try (Connection c = connect();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, testCaseId);
            ps.setString(2, finalName);
            ps.setString(3, payloadJson);
            ps.setString(4, generatorName);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    // ---------------------------------------------------------------------
    // build
    // ---------------------------------------------------------------------

    public record BuildRow(long id, String checksum, long sizeBytes,
                           String artifactPath, String status) { }

    public record BuildWithProject(long id, String version, int buildNumber,
                                   String checksum, long sizeBytes,
                                   String status, String projectName) { }

    public BuildRow getBuild(long buildId) throws SQLException {
        String sql = """
                SELECT id, checksum, size_bytes, artifact_path, status
                FROM build WHERE id = ?
                """;
        try (Connection c = connect();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, buildId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("build с id=" + buildId + " не найдена");
                }
                return new BuildRow(
                        rs.getLong("id"),
                        rs.getString("checksum"),
                        rs.getLong("size_bytes"),
                        rs.getString("artifact_path"),
                        rs.getString("status"));
            }
        }
    }

    public BuildWithProject getBuildWithProject(long buildId) throws SQLException {
        String sql = """
                SELECT b.id, b.version, b.build_number, b.checksum,
                       b.size_bytes, b.status, gp.name AS project_name
                FROM build b
                JOIN game_project gp ON gp.id = b.project_id
                WHERE b.id = ?
                """;
        try (Connection c = connect();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, buildId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    throw new SQLException("build с id=" + buildId + " не найдена");
                }
                return new BuildWithProject(
                        rs.getLong("id"),
                        rs.getString("version"),
                        rs.getInt("build_number"),
                        rs.getString("checksum"),
                        rs.getLong("size_bytes"),
                        rs.getString("status"),
                        rs.getString("project_name"));
            }
        }
    }

    public void updateBuildStatus(long buildId, String status) throws SQLException {
        String sql = "UPDATE build SET status = ? WHERE id = ?";
        try (Connection c = connect();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setLong(2, buildId);
            ps.executeUpdate();
        }
    }

    // ---------------------------------------------------------------------
    // test_run / test_run_result
    // ---------------------------------------------------------------------

    public List<TestRunResult> loadRunResultsByBuild(long buildId) throws SQLException {
        String sql = """
                SELECT tc.name, res.name
                FROM test_run tr
                JOIN test_case tc ON tc.id = tr.test_case_id
                JOIN test_run_result res ON res.id = tr.result_id
                WHERE tr.build_id = ?
                ORDER BY tc.name
                """;
        List<TestRunResult> result = new ArrayList<>();
        try (Connection c = connect();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, buildId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(new TestRunResult(
                            rs.getString(1),
                            JsonRunLoader.parseStatus(rs.getString(2))));
                }
            }
        }
        return result;
    }

    // ---------------------------------------------------------------------
    // bug / priority
    // ---------------------------------------------------------------------

    public List<Defect> loadDefectsForBuild(long buildId) throws SQLException {
        String sql = """
                SELECT b.id, p.name
                FROM bug b
                JOIN priority p ON p.id = b.priority_id
                JOIN test_run tr ON tr.id = b.test_run_id
                WHERE tr.build_id = ?
                ORDER BY b.id
                """;
        List<Defect> result = new ArrayList<>();
        try (Connection c = connect();
             PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setLong(1, buildId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    result.add(new Defect(
                            String.valueOf(rs.getLong(1)),
                            parsePriority(rs.getString(2))));
                }
            }
        }
        return result;
    }

    public static Priority parsePriority(String raw) {
        if (raw == null) return Priority.UNKNOWN;
        return switch (raw.trim().toUpperCase()) {
            case "CRITICAL" -> Priority.CRITICAL;
            case "HIGH"     -> Priority.HIGH;
            case "MEDIUM"   -> Priority.MEDIUM;
            case "LOW"      -> Priority.LOW;
            default         -> Priority.UNKNOWN;
        };
    }
}
