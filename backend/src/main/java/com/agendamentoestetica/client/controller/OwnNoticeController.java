package com.agendamentoestetica.client.controller;

import com.agendamentoestetica.client.dto.OwnNoticeDtos;
import com.agendamentoestetica.client.service.OwnNoticeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/me/notice-setting")
@Tag(name = "Área do cliente")
public class OwnNoticeController {

    private final OwnNoticeService notices;

    public OwnNoticeController(OwnNoticeService notices) {
        this.notices = notices;
    }

    @GetMapping
    @Operation(operationId = "getMyNoticeSetting", summary = "Ver se o próprio cliente recebe avisos pelo WhatsApp")
    public OwnNoticeDtos.Response get() {
        return notices.get();
    }

    @PutMapping
    @Operation(operationId = "changeMyNoticeSetting", summary = "Aceitar ou recusar os avisos pelo WhatsApp")
    public OwnNoticeDtos.Response change(@Valid @RequestBody OwnNoticeDtos.ChangeRequest request) {
        return notices.change(request.whatsapp());
    }
}
