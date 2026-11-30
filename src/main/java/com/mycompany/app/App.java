package com.mycompany.app;

import com.sun.net.httpserver.HttpServer;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Instant;

public class App {

    private static final String MESSAGE = "Hello World!";

    public App() {}

    public String getMessage() {
        return MESSAGE;
    }

    public static void main(String[] args) throws Exception {
        int port = Integer.parseInt(System.getenv().getOrDefault("PORT", "8080"));

        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

        // Health/landing page
        server.createContext("/", exchange -> {
            String html = """
                <!doctype html>
                <html>
                  <head><title>simple-java-maven-app</title></head>
                  <body style="font-family: sans-serif; text-align: center; margin-top: 15vh;">
                    <h1>&#9989; It's running!</h1>
                    <p>%s</p>
                    <p>Server time: %s</p>
                    <p>Try <a href="/health">/health</a></p>
                  </body>
                </html>
                """.formatted(new App().getMessage(), Instant.now());

            byte[] body = html.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "text/html; charset=utf-8");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream os = exchange.getResponseBody()) { os.write(body); }
        });

        // Health endpoint (useful for Docker/K8s probes)
        server.createContext("/health", exchange -> {
            byte[] body = "{\"status\":\"UP\"}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream os = exchange.getResponseBody()) { os.write(body); }
        });

        server.setExecutor(java.util.concurrent.Executors.newVirtualThreadPerTaskExecutor());
        server.start();
        System.out.println("Server started on http://localhost:" + port);
    }
}
