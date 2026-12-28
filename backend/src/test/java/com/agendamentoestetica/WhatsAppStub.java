package com.agendamentoestetica;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Faz o papel da Meta: recebe as mensagens e responde o que cada teste combinar para um número. */
public class WhatsAppStub {

    public static final String PHONE_NUMBER_ID = "100200300";
    public static final String ACCOUNT_ID = "400500600";
    public static final String TOKEN = "token-de-teste";
    public static final String APP_SECRET = "segredo-de-teste";
    public static final String VERIFY_TOKEN = "senha-do-webhook";

    private static final JsonMapper JSON = new JsonMapper();

    private final HttpServer server;
    private final List<JsonNode> messages = new CopyOnWriteArrayList<>();
    private final Map<String, Integer> errors = new ConcurrentHashMap<>();
    private final Map<String, JsonNode> templates = new ConcurrentHashMap<>();
    private final Map<String, String> statuses = new ConcurrentHashMap<>();
    private volatile boolean subscribed;

    public WhatsAppStub() throws IOException {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/" + PHONE_NUMBER_ID + "/messages", this::receiveMessage);
        server.createContext("/" + ACCOUNT_ID + "/message_templates", this::handleTemplates);
        server.createContext("/" + ACCOUNT_ID + "/subscribed_apps", this::subscribe);
        server.start();
    }

    public String url() {
        return "http://localhost:" + server.getAddress().getPort();
    }

    public void stop() {
        server.stop(0);
    }

    public void failFor(String number, int errorCode) {
        errors.put(number, errorCode);
    }

    public void acceptFor(String number) {
        errors.remove(number);
    }

    public List<JsonNode> messagesTo(String number) {
        return messages.stream()
                .filter(message -> number.equals(message.path("to").asString("")))
                .toList();
    }

    public Map<String, JsonNode> templates() {
        return templates;
    }

    public boolean isSubscribed() {
        return subscribed;
    }

    public void review(String template, String status) {
        statuses.put(template, status);
    }

    private void receiveMessage(HttpExchange exchange) throws IOException {
        JsonNode message = JSON.readTree(exchange.getRequestBody().readAllBytes());
        Integer error = errors.get(message.path("to").asString(""));
        if (!isAuthorized(exchange) || exchange.getRequestHeaders().getFirst("Content-Length") == null) {
            answer(exchange, 401, "{\"error\":{\"code\":190}}");
        } else if (error != null) {
            answer(exchange, 400, "{\"error\":{\"code\":%d}}".formatted(error));
        } else {
            messages.add(message);
            answer(exchange, 200, "{\"messages\":[{\"id\":\"wamid.1\"}]}");
        }
    }

    private void subscribe(HttpExchange exchange) throws IOException {
        subscribed = isAuthorized(exchange);
        answer(exchange, 200, "{\"success\":true}");
    }

    private void handleTemplates(HttpExchange exchange) throws IOException {
        if (!isAuthorized(exchange)) {
            answer(exchange, 401, "{\"error\":{\"code\":190}}");
        } else if ("POST".equals(exchange.getRequestMethod())) {
            JsonNode template = JSON.readTree(exchange.getRequestBody().readAllBytes());
            String name = template.path("name").asString("");
            templates.put(name, template);
            statuses.put(name, "PENDING");
            answer(exchange, 200, "{\"id\":\"1\",\"status\":\"PENDING\"}");
        } else {
            List<Map<String, String>> found = new ArrayList<>();
            statuses.forEach((name, status) -> found.add(
                    Map.of("name", name, "status", status, "category", "UTILITY", "language", "pt_BR")));
            answer(exchange, 200, JSON.writeValueAsString(Map.of("data", found)));
        }
    }

    private static boolean isAuthorized(HttpExchange exchange) {
        return ("Bearer " + TOKEN).equals(exchange.getRequestHeaders().getFirst("Authorization"));
    }

    private static void answer(HttpExchange exchange, int status, String json) throws IOException {
        byte[] body = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, body.length);
        try (var out = exchange.getResponseBody()) {
            out.write(body);
        }
    }
}
