package com.minibank;

import com.minibank.db.Database;
import com.minibank.db.SchemaSetup;
import com.minibank.menu.BankMenu;
import com.minibank.service.BankService;

import java.io.IOException;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Scanner;

/** The program starts here. */
public class App {

    public static void main(String[] args) {
        // Normally db.properties. Tests can pass another file name.
        Path configFile = Path.of(args.length > 0 ? args[0] : "db.properties");

        try {
            Database database = new Database(configFile);
            try (Connection connection = database.getConnection()) {
                SchemaSetup.createTables(connection);
                System.out.println("Mini Bank is connected to database: " + connection.getCatalog());
            }
            new BankMenu(new BankService(database), new Scanner(System.in)).run();
        } catch (IOException e) {
            stop(e.getMessage());
        } catch (SQLException e) {
            stop(Database.explain(e));
        }
    }

    private static void stop(String message) {
        System.err.println("Mini Bank could not start: " + message);
        System.exit(1);
    }
}
