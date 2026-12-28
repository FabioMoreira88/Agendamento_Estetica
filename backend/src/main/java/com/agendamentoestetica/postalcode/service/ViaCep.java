package com.agendamentoestetica.postalcode.service;

import com.agendamentoestetica.postalcode.config.PostalCodeSettings;
import com.agendamentoestetica.postalcode.dto.PostalCodeDtos;
import com.agendamentoestetica.shared.enums.ErrorCode;
import com.agendamentoestetica.shared.exception.ApiException;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.JsonNode;

/** Serviço público e gratuito. A API dos Correios exige contrato comercial. Veja docs/adr/0033-endereco-pelo-cep.md. */
@Service
public class ViaCep {

    private static final Logger LOG = LoggerFactory.getLogger(ViaCep.class);

    private final RestClient http;

    public ViaCep(PostalCodeSettings settings) {
        // Curtos, porque alguém espera na tela e pode preencher o endereço sem a consulta.
        JdkClientHttpRequestFactory requests = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build());
        requests.setReadTimeout(Duration.ofSeconds(5));
        http = RestClient.builder()
                .requestFactory(requests)
                .baseUrl(settings.apiUrl())
                .build();
    }

    /** @return vazio quando o CEP não existe */
    public Optional<PostalCodeDtos.Response> find(String digits) {
        JsonNode answer;
        try {
            answer = http.get().uri("/{digits}/json/", digits).retrieve().body(JsonNode.class);
        } catch (RestClientException ex) {
            LOG.warn("A consulta de CEP falhou: {}", ex.getClass().getSimpleName());
            throw unavailable();
        }
        if (answer != null && answer.has("erro")) {
            return Optional.empty();
        }
        String city = read(answer, "localidade");
        String state = read(answer, "uf");
        if (city == null || state == null) {
            LOG.warn("A consulta de CEP deu uma resposta que não se entende");
            throw unavailable();
        }
        return Optional.of(
                new PostalCodeDtos.Response(read(answer, "logradouro"), read(answer, "bairro"), city, state));
    }

    private static String read(JsonNode answer, String field) {
        String value = answer == null ? "" : answer.path(field).asString("").strip();
        return value.isEmpty() ? null : value;
    }

    private static ApiException unavailable() {
        return new ApiException(
                ErrorCode.POSTAL_CODE_UNAVAILABLE, "A busca de CEP não respondeu. Preencha o endereço.");
    }
}
