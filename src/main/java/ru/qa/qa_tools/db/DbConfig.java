package ru.qa.qa_tools.db;

public final class DbConfig {

    private DbConfig() { }

    public static String getJdbcUrl() {
        String url = System.getenv("QA_DB_JDBC_URL");
        if (url != null && !url.isBlank()) return url;
        String host = env("QA_DB_HOST", "localhost");
        String port = env("QA_DB_PORT", "5432");
        String name = env("QA_DB_NAME", "qa_tools");
        String user = env("QA_DB_USER", "qa_tester");
        String password = env("QA_DB_PASSWORD", "qa_tester");
        return String.format(
                "jdbc:postgresql://%s:%s/%s?user=%s&password=%s",
                host, port, name, user, password);
    }

    private static String env(String key, String def) {
        String v = System.getenv(key);
        return (v == null || v.isBlank()) ? def : v;
    }
}
