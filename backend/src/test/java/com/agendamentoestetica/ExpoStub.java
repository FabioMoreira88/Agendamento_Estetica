package com.agendamentoestetica;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Faz o papel do Expo: recebe os avisos e responde o que cada teste combinar para um celular. */
public class ExpoStub {

    public static final String TOKEN = "acesso-de-teste";

    private static final JsonMapper JSON = new JsonMapper();

    private final HttpServer server;
    private final List<JsonNode> messages = new CopyOnWriteArrayList<>();
    private final Map<String, String> errors = new ConcurrentHashMap<>();
    private final Map<String, String> lateErrors = new ConcurrentHashMap<>();
    private final Map<String, String> tickets = new ConcurrentHashMap<>();
    private volatile int status = 200;

    public ExpoStub() throws IOException {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/send", this::receive);
        server.createContext("/getReceipts", this::tell);
        server.start();
    }

    public String url() {
        return "http://localhost:" + server.getAddress().getPort();
    }

    public void stop() {
        server.stop(0);
    }

    /** O que o serviço responde a todos os pedidos, até mudar de novo. */
    public void answerWith(int status) {
        this.status = status;
    }

    /** Recusa já no envio. */
    public void failFor(String device, String error) {
        errors.put(device, error);
    }

    /** Aceita o envio e conta a falha só depois. */
    public void failLaterFor(String device, String error) {
        lateErrors.put(device, error);
    }

    public List<JsonNode> messagesTo(String device) {
        return messages.stream()
                .filter(message -> device.equals(message.path("to").asString("")))
                .toList();
    }

    private void receive(HttpExchange exchange) throws IOException {
        JsonNode sent = JSON.readTree(exchange.getRequestBody().readAllBytes());
        if (!isAccepted(exchange)) {
            return;
        }
        List<Map<String, Object>> answers = new ArrayList<>();
        for (JsonNode message : sent) {
            String device = message.path("to").asString("");
            String error = errors.get(device);
            if (error == null) {
                String ticket = UUID.randomUUID().toString();
                tickets.put(ticket, device);
                messages.add(message);
                answers.add(Map.of("status", "ok", "id", ticket));
            } else {
                answers.add(failure(error));
            }
        }
        answer(exchange, 200, Map.of("data", answers));
    }

    private void tell(HttpExchange exchange) throws IOException {
        JsonNode asked = JSON.readTree(exchange.getRequestBody().readAllBytes());
        if (!isAccepted(exchange)) {
            return;
        }
        Map<String, Object> receipts = new LinkedHashMap<>();
        for (JsonNode id : asked.path("ids")) {
            String device = tickets.get(id.asString(""));
            if (device != null) {
                String error = lateErrors.get(device);
                receipts.put(id.asString(""), error == null ? Map.of("status", "ok") : failure(error));
            }
        }
        answer(exchange, 200, Map.of("data", receipts));
    }

    private boolean isAccepted(HttpExchange exchange) throws IOException {
        int code = ("Bearer " + TOKEN).equals(exchange.getRequestHeaders().getFirst("Authorization")) ? status : 401;
        if (code != 200) {
            answer(exchange, code, Map.of("errors", List.of(Map.of("code", "ERROR"))));
        }
        return code == 200;
    }

    private static Map<String, Object> failure(String error) {
        return Map.of("status", "error", "message", "Falhou", "details", Map.of("error", error));
    }

    private static void answer(HttpExchange exchange, int status, Object answer) throws IOException {
        byte[] body = JSON.writeValueAsString(answer).getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(status, body.length);
        try (var out = exchange.getResponseBody()) {
            out.write(body);
        }
    }
}
