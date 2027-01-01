package com.minibank;

import com.minibank.db.Database;
import com.minibank.db.SchemaSetup;
import com.minibank.service.BankService;
import com.minibank.web.WebServer;

import java.awt.Desktop;
import java.io.IOException;
import java.net.BindException;
import java.net.URI;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;

/** Starts the website. App starts the console menu. Both use the same BankService. */
public class WebApp {

    private static final int PORT = 8090;
    private static final String ADDRESS = "http://localhost:" + PORT;

    public static void main(String[] args) {
        // start-website.bat passes "open", so the page opens in the browser by itself.
        boolean openBrowser = args.length > 0 && args[0].equals("open");

        try {
            Database database = new Database(Path.of("db.properties"));
            try (Connection connection = database.getConnection()) {
                SchemaSetup.createTables(connection);
            }
            new WebServer(new BankService(database), PORT).start();
            System.out.println("Mini Bank website is running at " + ADDRESS);
            System.out.println("Keep this window open. Close it to stop the website.");
            if (openBrowser) {
                openInBrowser();
            }
        } catch (BindException e) {
            if (openBrowser) {
                openInBrowser();
            }
            stop("Port " + PORT + " is already in use. The website may already be running at " + ADDRESS);
        } catch (IOException e) {
            stop(e.getMessage());
        } catch (SQLException e) {
            stop(Database.explain(e));
        }
    }

    private static void openInBrowser() {
        try {
            Desktop.getDesktop().browse(URI.create(ADDRESS));
        } catch (IOException | UnsupportedOperationException e) {
            System.out.println("Please open " + ADDRESS + " in your browser.");
        }
    }

    private static void stop(String message) {
        System.err.println("Mini Bank website could not start: " + message);
        System.exit(1);
    }
}
