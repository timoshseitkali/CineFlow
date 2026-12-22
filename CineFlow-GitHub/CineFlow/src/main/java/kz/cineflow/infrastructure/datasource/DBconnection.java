package kz.cineflow.infrastructure.datasource;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

public final class DBconnection {
    private static final Properties SETTINGS = defaults();
    private static final String URL = "jdbc:mysql://" + SETTINGS.getProperty("host")
            + ":" + SETTINGS.getProperty("port") + "/";
    private static String database = SETTINGS.getProperty("database");
    private static String user = SETTINGS.getProperty("user");
    private static String password = System.getenv("CINEFLOW_DB_PASSWORD");

    private DBconnection() {}

    public static Properties defaults() {
        var settings = new Properties();
        try (var input = DBconnection.class.getResourceAsStream("/db.properties")) {
            if (input == null) throw new IllegalStateException("Не найден файл db.properties");
            settings.load(input);
            return settings;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public static void configure(String dbName, String login, String pass) {
        database = dbName;
        user = login;
        password = pass;
    }

    public static Connection getConnection() throws SQLException {
        if (!database.matches("[a-zA-Z0-9_]+")) throw new SQLException("Проверьте имя базы.");
        // Учебный режим: TLS обязателен, подлинность сервера не проверяется.
        String url = URL + database + "?useSSL=true&requireSSL=true"
                + "&connectTimeout=8000&socketTimeout=15000&characterEncoding=UTF-8&rewriteBatchedStatements=true";
        return DriverManager.getConnection(url, user, password);
    }
}
