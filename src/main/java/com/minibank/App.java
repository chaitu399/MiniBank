package com.minibank;

import com.minibank.db.Database;
import com.minibank.db.SchemaSetup;

import java.io.IOException;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;

/** The program starts here. */
public class App {

    private static final int WRONG_LOGIN = 1045;
    private static final String CANNOT_REACH = "08S01";

    public static void main(String[] args) {
        // Normally db.properties. Tests can pass another file name.
        Path configFile = Path.of(args.length > 0 ? args[0] : "db.properties");

        try {
            Database database = new Database(configFile);
            try (Connection connection = database.getConnection()) {
                SchemaSetup.createTables(connection);
                System.out.println("Mini Bank is connected to database: " + connection.getCatalog());
            }
        } catch (IOException e) {
            stop(e.getMessage());
        } catch (SQLException e) {
            stop(explain(e));
        }
    }

    private static String explain(SQLException e) {
        if (e.getErrorCode() == WRONG_LOGIN) {
            return "MySQL rejected the username or password. Check db.properties.";
        }
        if (CANNOT_REACH.equals(e.getSQLState())) {
            return "Cannot reach MySQL. Is it running, and is the port in db.url correct?";
        }
        return "Database error: " + e.getMessage();
    }

    private static void stop(String message) {
        System.err.println("Mini Bank could not start: " + message);
        System.exit(1);
    }
}
