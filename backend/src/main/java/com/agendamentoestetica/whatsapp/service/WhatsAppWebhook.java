package com.agendamentoestetica.whatsapp.service;

import com.agendamentoestetica.shared.exception.ApiException;
import com.agendamentoestetica.whatsapp.MessageDelivered;
import com.agendamentoestetica.whatsapp.MessageFailed;
import com.agendamentoestetica.whatsapp.ReplyReceived;
import com.agendamentoestetica.whatsapp.config.WhatsAppSettings;
import com.agendamentoestetica.whatsapp.enums.WhatsAppResult;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Lê o que a Meta conta sobre as mensagens. Ela repete a chamada até receber uma resposta de sucesso. */
@Service
public class WhatsAppWebhook {

    private static final String ALGORITHM = "HmacSHA256";
    private static final String PREFIX = "sha256=";

    private final WhatsAppSettings settings;
    private final JsonMapper json;
    private final ApplicationEventPublisher events;

    public WhatsAppWebhook(WhatsAppSettings settings, JsonMapper json, ApplicationEventPublisher events) {
        this.settings = settings;
        this.json = json;
        this.events = events;
    }

    /** Se quem está cadastrando o endereço conhece a senha combinada. */
    public boolean isOwner(String verifyToken) {
        return settings.isComplete() && verifyToken != null && sameBytes(settings.verifyToken(), verifyToken);
    }

    /** @throws ApiException se a chamada não foi assinada pela Meta */
    @Transactional
    public void receive(byte[] body, String signature) {
        if (!settings.isComplete()
                || signature == null
                || !sameBytes(PREFIX + HexFormat.of().formatHex(sign(body)), signature)) {
            throw ApiException.forbidden("Assinatura inválida.");
        }
        for (JsonNode entry : json.readTree(body).path("entry")) {
            for (JsonNode change : entry.path("changes")) {
                JsonNode value = change.path("value");
                // A mesma conta pode ter outros números, que não são nossos.
                if (settings.phoneNumberId()
                        .equals(value.path("metadata").path("phone_number_id").asString(""))) {
                    value.path("statuses").forEach(this::readStatus);
                    value.path("messages").forEach(this::readMessage);
                }
            }
        }
    }

    private void readStatus(JsonNode status) {
        UUID id;
        try {
            id = UUID.fromString(status.path("biz_opaque_callback_data").asString(""));
        } catch (IllegalArgumentException ex) {
            // Não foi este sistema que enviou.
            return;
        }
        switch (status.path("status").asString("")) {
            // Quem já leu recebeu, e a Meta pode mandar só a leitura.
            case "delivered", "read" -> events.publishEvent(new MessageDelivered(id));
            case "failed" ->
                events.publishEvent(new MessageFailed(
                        id,
                        WhatsAppResult.ofErrorCode(
                                status.path("errors").path(0).path("code").asInt(-1))));
            default -> {}
        }
    }

    private void readMessage(JsonNode message) {
        String text = message.path("text").path("body").asString("");
        String from = message.path("from").asString("");
        if (!text.isBlank() && !from.isBlank()) {
            events.publishEvent(new ReplyReceived(from, text));
        }
    }

    private byte[] sign(byte[] body) {
        try {
            Mac mac = Mac.getInstance(ALGORITHM);
            mac.init(new SecretKeySpec(settings.appSecret().getBytes(StandardCharsets.UTF_8), ALGORITHM));
            return mac.doFinal(body);
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException(ex);
        }
    }

    /** O tempo da comparação não pode revelar quanto do valor está certo. */
    private static boolean sameBytes(String expected, String given) {
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8), given.getBytes(StandardCharsets.UTF_8));
    }
}
