package com.minibank.db;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/** Creates the tables from schema.sql if they do not exist yet. */
public class SchemaSetup {

    public static void createTables(Connection connection) throws SQLException, IOException {
        // Simple split: schema.sql must not use ';' inside comments or text.
        for (String sql : readSchema().split(";")) {
            if (!sql.isBlank()) {
                try (PreparedStatement statement = connection.prepareStatement(sql)) {
                    statement.execute();
                }
            }
        }
    }

    private static String readSchema() throws IOException {
        try (InputStream in = SchemaSetup.class.getResourceAsStream("/schema.sql")) {
            if (in == null) {
                throw new IOException("schema.sql is missing from src/main/resources.");
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
