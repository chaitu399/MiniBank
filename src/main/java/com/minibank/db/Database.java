package com.minibank.db;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Properties;

/** Reads the config file and opens connections to MySQL. */
public class Database {

    private static final int WRONG_LOGIN = 1045;
    private static final String CANNOT_REACH = "08S01";

    private final String url;
    private final String user;
    private final String password;

    public Database(Path configFile) throws IOException {
        if (!Files.exists(configFile)) {
            throw new IOException("Config file not found: " + configFile
                    + ". Copy db.properties.example to db.properties and fill it in.");
        }

        Properties config = new Properties();
        try (Reader reader = Files.newBufferedReader(configFile)) {
            config.load(reader);
        }

        url = required(config, "db.url");
        user = required(config, "db.user");
        password = required(config, "db.password");
    }

    /** Whoever calls this must close the connection (use try-with-resources). */
    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(url, user, password);
    }

    /** Turns a database error into a message a person can understand. */
    public static String explain(SQLException e) {
        if (e.getErrorCode() == WRONG_LOGIN) {
            return "MySQL rejected the username or password. Check db.properties.";
        }
        if (CANNOT_REACH.equals(e.getSQLState())) {
            return "Cannot reach MySQL. Is it running, and is the port in db.url correct?";
        }
        return "Database error: " + e.getMessage();
    }

    private static String required(Properties config, String key) throws IOException {
        String value = config.getProperty(key);
        if (value == null || value.isBlank()) {
            throw new IOException("Please fill in " + key + " in your config file.");
        }
        return value;
    }
}
