package com.agendamentoestetica.professional.controller;

import com.agendamentoestetica.professional.dto.OwnProfessionalDtos;
import com.agendamentoestetica.professional.service.OwnProfessionalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/me/professional")
@Tag(name = "Área do profissional")
public class OwnProfessionalController {

    private final OwnProfessionalService professionals;

    public OwnProfessionalController(OwnProfessionalService professionals) {
        this.professionals = professionals;
    }

    @GetMapping
    @Operation(
            operationId = "getMyProfessional",
            summary = "Consultar o próprio cadastro de profissional",
            description = "Responde 404 quando o usuário não está ligado a um profissional ativo")
    public OwnProfessionalDtos.Response get() {
        return professionals.get();
    }
}
