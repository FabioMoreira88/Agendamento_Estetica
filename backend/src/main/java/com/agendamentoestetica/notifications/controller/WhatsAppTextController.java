package com.agendamentoestetica.notifications.controller;

import com.agendamentoestetica.notifications.dto.NotificationDtos;
import com.agendamentoestetica.notifications.service.WhatsAppTextService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/whatsapp-texts")
@Tag(name = "Avisos")
public class WhatsAppTextController {

    private final WhatsAppTextService texts;

    public WhatsAppTextController(WhatsAppTextService texts) {
        this.texts = texts;
    }

    @GetMapping
    @Operation(operationId = "listWhatsAppTexts", summary = "Ver a aprovação dos textos dos avisos na Meta")
    public List<NotificationDtos.TextResponse> list() {
        return texts.list();
    }

    @PostMapping("/submission")
    @Operation(
            operationId = "submitWhatsAppTexts",
            summary = "Enviar para aprovação os textos que a Meta ainda não conhece")
    public List<NotificationDtos.TextResponse> submit() {
        return texts.submit();
    }
}
