package com.agendamentoestetica.whatsapp.service;

import com.agendamentoestetica.shared.exception.ApiException;
import com.agendamentoestetica.whatsapp.TemplateMessage;
import com.agendamentoestetica.whatsapp.TemplateReview;
import com.agendamentoestetica.whatsapp.TemplateText;
import com.agendamentoestetica.whatsapp.WhatsApp;
import com.agendamentoestetica.whatsapp.config.WhatsAppSettings;
import com.agendamentoestetica.whatsapp.enums.TemplateStatus;
import com.agendamentoestetica.whatsapp.enums.WhatsAppResult;
import java.net.ConnectException;
import java.net.http.HttpClient;
import java.net.http.HttpConnectTimeoutException;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.BufferingClientHttpRequestFactory;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.JsonNode;

/** Usa a API de nuvem do WhatsApp, oferecida pela própria Meta. */
@Service
public class CloudWhatsApp implements WhatsApp {

    private static final Logger LOG = LoggerFactory.getLogger(CloudWhatsApp.class);
    private static final String LANGUAGE = "pt_BR";

    private final WhatsAppSettings settings;
    private final RestClient http;

    public CloudWhatsApp(WhatsAppSettings settings) {
        this.settings = settings;
        JdkClientHttpRequestFactory requests = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(Duration.ofSeconds(10))
                .build());
        requests.setReadTimeout(Duration.ofSeconds(20));
        http = RestClient.builder()
                // Manda o tamanho do corpo. Sem ele, alguns servidores leem um pedido vazio.
                .requestFactory(new BufferingClientHttpRequestFactory(requests))
                .baseUrl(settings.apiUrl())
                .defaultHeaders(headers -> headers.setBearerAuth(settings.token()))
                .defaultStatusHandler(status -> true, (request, response) -> {})
                .build();
    }

    @Override
    public boolean isConfigured() {
        return settings.isComplete();
    }

    @Override
    public WhatsAppResult send(TemplateMessage message) {
        if (!isConfigured()) {
            return WhatsAppResult.UNAVAILABLE;
        }
        Map<String, Object> body = Map.of(
                "messaging_product", "whatsapp",
                "recipient_type", "individual",
                "to", message.to(),
                "type", "template",
                "template",
                        Map.of(
                                "name", message.template(),
                                "language", Map.of("code", LANGUAGE),
                                "components", List.of(Map.of("type", "body", "parameters", parameters(message)))),
                "biz_opaque_callback_data", message.id().toString());
        WhatsAppResult result;
        try {
            JsonNode answer = post(settings.phoneNumberId() + "/messages", body);
            if (answer != null && answer.has("messages")) {
                return WhatsAppResult.ACCEPTED;
            }
            // Sem mensagem e sem erro, a resposta não é da Meta. Pode ter vindo de algo no caminho.
            result = answer != null && answer.has("error")
                    ? WhatsAppResult.ofErrorCode(errorCode(answer))
                    : WhatsAppResult.UNAVAILABLE;
            LOG.warn("O WhatsApp recusou uma mensagem: {} (código {})", result, errorCode(answer));
        } catch (ResourceAccessException ex) {
            result = isConnectFailure(ex) ? WhatsAppResult.UNAVAILABLE : WhatsAppResult.UNKNOWN;
            LOG.warn("Falha ao falar com o WhatsApp: {}", result);
        } catch (RestClientException ex) {
            // A resposta chegou, mas não é um JSON: é uma página de erro de algum servidor no caminho.
            result = WhatsAppResult.UNAVAILABLE;
            LOG.warn("O WhatsApp deu uma resposta que não se entende");
        }
        return result;
    }

    @Override
    public Map<String, TemplateReview> findReviews() {
        JsonNode answer = call(() -> http.get()
                .uri(uri -> uri.path("/" + settings.accountId() + "/message_templates")
                        .queryParam("fields", "name,status,category,language,rejected_reason")
                        .queryParam("limit", 200)
                        .build())
                .retrieve()
                .body(JsonNode.class));
        Map<String, TemplateReview> reviews = new HashMap<>();
        for (JsonNode template : answer.path("data")) {
            if (LANGUAGE.equals(template.path("language").asString(""))) {
                String reason = template.path("rejected_reason").asString("");
                reviews.put(
                        template.path("name").asString(""),
                        new TemplateReview(
                                toStatus(template.path("status").asString("")),
                                "MARKETING".equals(template.path("category").asString("")),
                                reason.isEmpty() || "NONE".equals(reason) ? null : reason));
            }
        }
        return reviews;
    }

    @Override
    public void subscribe() {
        call(() -> post(settings.accountId() + "/subscribed_apps", Map.of()));
    }

    @Override
    public void submit(TemplateText text) {
        call(() -> post(
                settings.accountId() + "/message_templates",
                Map.of(
                        "name", text.name(),
                        "category", "UTILITY",
                        "language", LANGUAGE,
                        "components",
                                List.of(
                                        Map.of(
                                                "type", "BODY",
                                                "text", text.body(),
                                                "example", Map.of("body_text", List.of(text.examples()))),
                                        Map.of("type", "FOOTER", "text", text.footer())))));
    }

    private JsonNode post(String path, Map<String, Object> body) {
        return http.post()
                .uri("/" + path)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(JsonNode.class);
    }

    /** Para o que uma pessoa pediu na tela: a falha aparece para ela, em vez de ir para a fila. */
    private JsonNode call(Supplier<JsonNode> request) {
        if (!isConfigured()) {
            throw ApiException.conflict("O servidor ainda não tem o WhatsApp configurado.");
        }
        JsonNode answer;
        try {
            answer = request.get();
        } catch (RestClientException ex) {
            LOG.warn("Falha ao falar com o WhatsApp: {}", ex.getClass().getSimpleName());
            throw ApiException.conflict("O WhatsApp não respondeu. Tente de novo em alguns minutos.");
        }
        if (answer == null || answer.has("error")) {
            int code = errorCode(answer);
            LOG.warn("O WhatsApp recusou um pedido sobre os textos (código {})", code);
            throw ApiException.conflict(
                    WhatsAppResult.ofErrorCode(code) == WhatsAppResult.ACCOUNT_REFUSED
                            ? "A Meta recusou o acesso do sistema. Confira o acesso configurado no servidor."
                            : "A Meta recusou o pedido (código %d).".formatted(code));
        }
        return answer;
    }

    private static List<Map<String, String>> parameters(TemplateMessage message) {
        return message.values().stream()
                // A Meta recusa valores com quebras de linha ou muitos espaços seguidos.
                .map(value -> Map.of("type", "text", "text", value.strip().replaceAll("\\s+", " ")))
                .toList();
    }

    private static int errorCode(JsonNode answer) {
        return answer == null ? -1 : answer.path("error").path("code").asInt(-1);
    }

    private static boolean isConnectFailure(ResourceAccessException ex) {
        return ex.getCause() instanceof ConnectException || ex.getCause() instanceof HttpConnectTimeoutException;
    }

    private static TemplateStatus toStatus(String status) {
        return switch (status) {
            case "APPROVED" -> TemplateStatus.APPROVED;
            case "REJECTED" -> TemplateStatus.REJECTED;
            case "PAUSED", "DISABLED" -> TemplateStatus.PAUSED;
            default -> TemplateStatus.IN_REVIEW;
        };
    }
}
