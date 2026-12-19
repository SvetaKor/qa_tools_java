package ru.qa.qa_tools.support;

import ru.qa.qa_tools.db.Repository;
import ru.qa.qa_tools.model.Defect;
import ru.qa.qa_tools.model.TestRunResult;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Подменяет Repository в юнит-тестах без подключения к PostgreSQL.
 * Наследуется от Repository, переопределяет нужные методы.
 */
public class FakeRepository extends Repository {

    public BuildRow buildToReturn;
    public final List<Object[]> savedTestData = new ArrayList<>();
    public final List<String[]> statusUpdates = new ArrayList<>();
    public List<TestRunResult> runResults = List.of();
    public List<Defect> defects = List.of();

    public FakeRepository() {
        super("jdbc:postgresql://unused"); // подключение не выполняется
    }

    @Override
    public long saveTestData(List<Map<String, Object>> records, long testCaseId,
                             String name, String generatorName) {
        savedTestData.add(new Object[]{records, testCaseId, name, generatorName});
        return 1L;
    }

    @Override
    public BuildRow getBuild(long buildId) throws SQLException {
        if (buildToReturn == null) throw new SQLException("build с id=" + buildId + " не найдена");
        return buildToReturn;
    }

    @Override
    public void updateBuildStatus(long buildId, String status) {
        statusUpdates.add(new String[]{String.valueOf(buildId), status});
    }

    @Override
    public List<TestRunResult> loadRunResultsByBuild(long buildId) {
        return runResults;
    }

    @Override
    public List<Defect> loadDefectsForBuild(long buildId) {
        return defects;
    }
}
