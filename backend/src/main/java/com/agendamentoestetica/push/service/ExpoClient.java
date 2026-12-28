package com.agendamentoestetica.push.service;

import com.agendamentoestetica.push.PushMessage;
import com.agendamentoestetica.push.config.PushSettings;
import com.agendamentoestetica.push.enums.PushResult;
import java.net.ConnectException;
import java.net.http.HttpClient;
import java.net.http.HttpConnectTimeoutException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.BufferingClientHttpRequestFactory;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.JsonNode;

/** Conversa com o serviço de envio do Expo. Não guarda nada. */
@Service
public class ExpoClient {

    private static final Logger LOG = LoggerFactory.getLogger(ExpoClient.class);

    /** O mesmo nome que o aplicativo cria no Android. Sem ele, o Android não mostra o aviso. */
    private static final String ANDROID_CHANNEL = "avisos";

    private final PushSettings settings;
    private final RestClient http;

    public ExpoClient(PushSettings settings) {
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
                .defaultHeaders(headers -> headers.setBearerAuth(settings.accessToken()))
                .defaultStatusHandler(status -> true, (request, response) -> {})
                .build();
    }

    /** @param tickets um por endereço, na mesma ordem, quando o pedido inteiro foi aceito */
    public record Answer(PushResult result, List<Ticket> tickets) {}

    /** @param id para perguntar depois o que aconteceu. Só quando foi aceito */
    public record Ticket(PushResult result, String id) {}

    public boolean isConfigured() {
        return settings.isComplete();
    }

    public Answer send(PushMessage message, List<String> tokens) {
        PushResult failure;
        try {
            ResponseEntity<JsonNode> response =
                    post("send", tokens.stream().map(token -> toBody(message, token)).toList());
            JsonNode data = response.getBody() == null ? null : response.getBody().path("data");
            if (response.getStatusCode().is2xxSuccessful() && data != null && data.size() == tokens.size()) {
                List<Ticket> tickets = new ArrayList<>();
                for (JsonNode ticket : data) {
                    tickets.add(new Ticket(toResult(ticket), ticket.path("id").asString("")));
                }
                return new Answer(PushResult.ACCEPTED, tickets);
            }
            failure = toFailure(response);
        } catch (ResourceAccessException ex) {
            failure = ex.getCause() instanceof ConnectException || ex.getCause() instanceof HttpConnectTimeoutException
                    ? PushResult.UNAVAILABLE
                    : PushResult.UNKNOWN;
        } catch (RestClientException ex) {
            // A resposta chegou, mas não é um JSON: é uma página de erro de algum servidor no caminho.
            failure = PushResult.UNAVAILABLE;
        }
        LOG.warn("O serviço de avisos no celular não aceitou um envio: {}", failure);
        return new Answer(failure, List.of());
    }

    /** O que aconteceu com cada senha. Vazio se o serviço não respondeu. As que faltam ainda não têm resposta. */
    public Optional<Map<String, PushResult>> findReceipts(Collection<String> ticketIds) {
        try {
            ResponseEntity<JsonNode> response = post("getReceipts", Map.of("ids", ticketIds));
            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                Map<String, PushResult> receipts = new HashMap<>();
                response.getBody()
                        .path("data")
                        .properties()
                        .forEach(receipt -> receipts.put(receipt.getKey(), toResult(receipt.getValue())));
                return Optional.of(receipts);
            }
            LOG.warn("O serviço de avisos no celular recusou a consulta: {}", response.getStatusCode());
        } catch (RestClientException ex) {
            LOG.warn("Falha ao consultar os avisos no celular: {}", ex.getClass().getSimpleName());
        }
        return Optional.empty();
    }

    private ResponseEntity<JsonNode> post(String path, Object body) {
        return http.post()
                .uri("/" + path)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .toEntity(JsonNode.class);
    }

    private static Map<String, Object> toBody(PushMessage message, String token) {
        Map<String, Object> body = new HashMap<>(Map.of(
                "to", token,
                "title", message.title(),
                "body", message.body(),
                "data", message.data(),
                "sound", "default",
                "channelId", ANDROID_CHANNEL,
                // Sem isto, o Android pode segurar o aviso até a pessoa pegar o celular.
                "priority", "high"));
        if (message.validUntil() != null) {
            body.put(
                    "ttl",
                    Math.max(0, Duration.between(Instant.now(), message.validUntil()).toSeconds()));
        }
        return body;
    }

    private static PushResult toFailure(ResponseEntity<JsonNode> response) {
        int status = response.getStatusCode().value();
        if (status == 401 || status == 403) {
            return PushResult.NOT_AUTHENTICATED;
        }
        return status == 429 || status >= 500 || status < 400 ? PushResult.UNAVAILABLE : PushResult.REFUSED;
    }

    /** A mensagem de erro fica fora do registro, porque cita o endereço do celular. */
    private static PushResult toResult(JsonNode answer) {
        if ("ok".equals(answer.path("status").asString(""))) {
            return PushResult.ACCEPTED;
        }
        String error = answer.path("details").path("error").asString("");
        LOG.warn("Um aviso no celular foi recusado: {}", error);
        return switch (error) {
            case "DeviceNotRegistered" -> PushResult.NO_DEVICE;
            case "MessageRateExceeded" -> PushResult.UNAVAILABLE;
            default -> PushResult.REFUSED;
        };
    }
}
