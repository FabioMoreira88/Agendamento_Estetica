package com.agendamentoestetica;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/** Faz o papel do ViaCEP. Um CEP que o teste não combinou não existe. */
public class ViaCepStub {

    private final HttpServer server;
    private final Map<String, String> answers = new ConcurrentHashMap<>();
    private final Map<String, AtomicInteger> asked = new ConcurrentHashMap<>();

    public ViaCepStub() throws IOException {
        server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
        server.createContext("/ws/", this::answer);
        server.start();
    }

    public String url() {
        return "http://localhost:" + server.getAddress().getPort() + "/ws";
    }

    public void stop() {
        server.stop(0);
    }

    public void answer(String postalCode, String json) {
        answers.put(postalCode, json);
    }

    public int timesAsked(String postalCode) {
        return asked.getOrDefault(postalCode, new AtomicInteger()).get();
    }

    private void answer(HttpExchange exchange) throws IOException {
        String postalCode = exchange.getRequestURI().getPath().split("/")[2];
        asked.computeIfAbsent(postalCode, ignored -> new AtomicInteger()).incrementAndGet();
        byte[] body =
                answers.getOrDefault(postalCode, "{\"erro\": \"true\"}").getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
        exchange.sendResponseHeaders(body.length == 0 ? 500 : 200, body.length == 0 ? -1 : body.length);
        try (var out = exchange.getResponseBody()) {
            out.write(body);
        }
    }
}
