package com.minibank.web;

import com.minibank.db.Database;
import com.minibank.service.BankException;
import com.minibank.service.BankService;
import com.minibank.service.InputParser;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Executors;

/**
 * A small web server that comes with the JDK. It does the same job as BankMenu:
 * read the input, call BankService, show the answer. No SQL and no bank rules here.
 */
public class WebServer {

    private static final int MAX_BODY_BYTES = 8 * 1024;

    private final BankService bank;
    private final HttpServer server;
    private final Set<String> allowedHosts;

    public WebServer(BankService bank, int port) throws IOException {
        this.bank = bank;
        this.allowedHosts = Set.of("localhost:" + port, "127.0.0.1:" + port);
        // The loopback address means only this computer can open the website.
        this.server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 0);
        this.server.setExecutor(Executors.newFixedThreadPool(8));
        this.server.createContext("/", this::handle);
    }

    public void start() {
        server.start();
    }

    private void handle(HttpExchange exchange) throws IOException {
        try (exchange) {
            try {
                if (!isFromOurPage(exchange)) {
                    sendJson(exchange, 403, Json.error("This request did not come from the Mini Bank page."));
                    return;
                }
                switch (exchange.getRequestMethod()) {
                    case "GET" -> get(exchange);
                    case "POST" -> post(exchange);
                    default -> sendJson(exchange, 405, Json.error("Only GET and POST are supported."));
                }
            } catch (BankException e) {
                sendJson(exchange, 400, Json.error(e.getMessage()));
            } catch (SQLException e) {
                sendJson(exchange, 503, Json.error(Database.explain(e)));
            } catch (RuntimeException e) {
                e.printStackTrace();
                sendJson(exchange, 500, Json.error("Something went wrong in the server."));
            }
        }
    }

    /** Stops other websites open in the same browser from using the bank. */
    private boolean isFromOurPage(HttpExchange exchange) {
        String host = exchange.getRequestHeaders().getFirst("Host");
        String origin = exchange.getRequestHeaders().getFirst("Origin");
        return host != null && allowedHosts.contains(host)
                && (origin == null || origin.equals("http://" + host));
    }

    private void get(HttpExchange exchange) throws IOException, BankException, SQLException {
        switch (exchange.getRequestURI().getPath()) {
            case "/" -> sendFile(exchange, "index.html", "text/html; charset=utf-8");
            case "/style.css" -> sendFile(exchange, "style.css", "text/css; charset=utf-8");
            case "/app.js" -> sendFile(exchange, "app.js", "text/javascript; charset=utf-8");
            case "/favicon.svg" -> sendFile(exchange, "favicon.svg", "image/svg+xml");
            case "/api/accounts" -> sendJson(exchange, 200, Json.accounts(bank.getAllAccounts()));
            case "/api/transactions" -> {
                String account = parseForm(exchange.getRequestURI().getRawQuery()).get("account");
                sendJson(exchange, 200, Json.transactions(account == null
                        ? bank.getAllHistory()
                        : bank.getHistory(InputParser.accountNumber(account))));
            }
            default -> sendJson(exchange, 404, Json.error("Page not found."));
        }
    }

    private void post(HttpExchange exchange) throws IOException, BankException, SQLException {
        byte[] body = exchange.getRequestBody().readNBytes(MAX_BODY_BYTES + 1);
        if (body.length > MAX_BODY_BYTES) {
            sendJson(exchange, 413, Json.error("The request is too large."));
            return;
        }
        Map<String, String> form = parseForm(new String(body, StandardCharsets.UTF_8));

        switch (exchange.getRequestURI().getPath()) {
            case "/api/accounts" -> sendJson(exchange, 201, Json.account(
                    bank.createAccount(field(form, "name"))));
            case "/api/deposit" -> sendJson(exchange, 200, Json.account(
                    bank.deposit(InputParser.accountNumber(field(form, "account")),
                            InputParser.amount(field(form, "amount")))));
            case "/api/withdraw" -> sendJson(exchange, 200, Json.account(
                    bank.withdraw(InputParser.accountNumber(field(form, "account")),
                            InputParser.amount(field(form, "amount")))));
            case "/api/transfer" -> sendJson(exchange, 200, Json.account(
                    bank.transfer(InputParser.accountNumber(field(form, "account")),
                            InputParser.accountNumber(field(form, "to")),
                            InputParser.amount(field(form, "amount")))));
            default -> sendJson(exchange, 404, Json.error("Page not found."));
        }
    }

    private static String field(Map<String, String> form, String name) {
        return form.getOrDefault(name, "");
    }

    /** Reads text like "account=2&amount=500" into a map. */
    private static Map<String, String> parseForm(String text) throws BankException {
        Map<String, String> form = new HashMap<>();
        if (text == null || text.isEmpty()) {
            return form;
        }
        try {
            for (String pair : text.split("&")) {
                String[] parts = pair.split("=", 2);
                form.put(URLDecoder.decode(parts[0], StandardCharsets.UTF_8),
                        parts.length == 2 ? URLDecoder.decode(parts[1], StandardCharsets.UTF_8) : "");
            }
        } catch (IllegalArgumentException e) {
            throw new BankException("The request could not be read.");
        }
        return form;
    }

    private static void sendFile(HttpExchange exchange, String name, String contentType) throws IOException {
        try (InputStream in = WebServer.class.getResourceAsStream("/web/" + name)) {
            if (in == null) {
                throw new IllegalStateException("Missing file: src/main/resources/web/" + name);
            }
            send(exchange, 200, contentType, in.readAllBytes());
        }
    }

    private static void sendJson(HttpExchange exchange, int status, String json) throws IOException {
        send(exchange, status, "application/json; charset=utf-8", json.getBytes(StandardCharsets.UTF_8));
    }

    private static void send(HttpExchange exchange, int status, String contentType, byte[] body)
            throws IOException {
        var headers = exchange.getResponseHeaders();
        headers.set("Content-Type", contentType);
        headers.set("Cache-Control", "no-store");
        headers.set("X-Content-Type-Options", "nosniff");
        headers.set("Content-Security-Policy", "default-src 'self'; frame-ancestors 'none'");
        exchange.sendResponseHeaders(status, body.length);
        exchange.getResponseBody().write(body);
    }
}
