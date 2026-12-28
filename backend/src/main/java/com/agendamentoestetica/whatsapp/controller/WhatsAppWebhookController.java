package com.agendamentoestetica.whatsapp.controller;

import com.agendamentoestetica.shared.exception.ApiException;
import com.agendamentoestetica.whatsapp.service.WhatsAppWebhook;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Chamado pela Meta, e não pelos aplicativos. Por isso não aparece no contrato da API. */
@Hidden
@RestController
@RequestMapping("/api/v1/webhooks/whatsapp")
public class WhatsAppWebhookController {

    private final WhatsAppWebhook webhook;

    public WhatsAppWebhookController(WhatsAppWebhook webhook) {
        this.webhook = webhook;
    }

    /** No cadastro do endereço, a Meta espera de volta o desafio que mandou. */
    @GetMapping(produces = MediaType.TEXT_PLAIN_VALUE)
    public String verify(
            @RequestParam("hub.verify_token") String verifyToken, @RequestParam("hub.challenge") String challenge) {
        if (!webhook.isOwner(verifyToken)) {
            throw ApiException.forbidden("Senha do webhook inválida.");
        }
        return challenge;
    }

    /** O corpo vem em bytes porque a assinatura vale para eles, e não para o JSON depois de lido. */
    @PostMapping
    public void receive(
            @RequestBody byte[] body,
            @RequestHeader(name = "X-Hub-Signature-256", required = false) String signature) {
        webhook.receive(body, signature);
    }
}
