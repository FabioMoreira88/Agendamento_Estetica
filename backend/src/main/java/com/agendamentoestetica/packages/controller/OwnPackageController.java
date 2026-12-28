package com.agendamentoestetica.packages.controller;

import com.agendamentoestetica.packages.dto.ClientPackageDtos;
import com.agendamentoestetica.packages.service.ClientPackageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/me/packages")
@Tag(name = "Área do cliente")
public class OwnPackageController {

    private final ClientPackageService packages;

    public OwnPackageController(ClientPackageService packages) {
        this.packages = packages;
    }

    @GetMapping
    @Operation(operationId = "listMyPackages", summary = "Ver os próprios pacotes e as sessões que restam")
    public List<ClientPackageDtos.Response> list() {
        return packages.listOwn();
    }
}
