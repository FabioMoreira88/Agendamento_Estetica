package com.agendamentoestetica.organization.controller;

import com.agendamentoestetica.organization.dto.CompanySettingDtos;
import com.agendamentoestetica.organization.service.CompanySettingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/company-settings")
@Tag(name = "Configurações da empresa")
public class CompanySettingController {

    private final CompanySettingService settings;

    public CompanySettingController(CompanySettingService settings) {
        this.settings = settings;
    }

    @PutMapping
    @PreAuthorize("hasAuthority('unit:manage')")
    @Operation(
            operationId = "changeCompanySettings",
            summary = "Mudar as configurações da empresa",
            description = "Os valores atuais vêm no perfil de quem entrou")
    public CompanySettingDtos.Response change(@Valid @RequestBody CompanySettingDtos.Request request) {
        return settings.change(request);
    }
}
