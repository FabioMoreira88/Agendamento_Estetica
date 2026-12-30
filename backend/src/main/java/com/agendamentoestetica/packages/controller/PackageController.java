package com.agendamentoestetica.packages.controller;

import com.agendamentoestetica.packages.dto.ClientPackageDtos;
import com.agendamentoestetica.packages.dto.TemplateDtos;
import com.agendamentoestetica.packages.enums.PackageStatus;
import com.agendamentoestetica.packages.service.ClientPackageService;
import com.agendamentoestetica.packages.service.CoverageService;
import com.agendamentoestetica.packages.service.TemplateService;
import com.agendamentoestetica.packages.specification.ClientPackageFilter;
import com.agendamentoestetica.shared.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** As permissões dependem da unidade, então são conferidas nos serviços. */
@RestController
@RequestMapping("/api/v1")
@Tag(name = "Pacotes")
public class PackageController {

    private final TemplateService templates;
    private final ClientPackageService packages;
    private final CoverageService coverage;

    public PackageController(TemplateService templates, ClientPackageService packages, CoverageService coverage) {
        this.templates = templates;
        this.packages = packages;
        this.coverage = coverage;
    }

    @GetMapping("/package-templates")
    @Operation(operationId = "listPackageTemplates", summary = "Listar os pacotes oferecidos, por nome")
    public List<TemplateDtos.Response> listTemplates(@RequestParam(required = false) UUID unitId) {
        return templates.list(unitId);
    }

    @PostMapping("/package-templates")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(operationId = "createPackageTemplate", summary = "Cadastrar um pacote")
    public TemplateDtos.Response createTemplate(@Valid @RequestBody TemplateDtos.CreateRequest request) {
        return templates.create(request);
    }

    @PutMapping("/package-templates/{id}")
    @Operation(
            operationId = "updatePackageTemplate",
            summary = "Editar ou desativar um pacote",
            description = "Os pacotes já vendidos não mudam")
    public TemplateDtos.Response updateTemplate(
            @PathVariable UUID id, @Valid @RequestBody TemplateDtos.UpdateRequest request) {
        return templates.update(id, request);
    }

    @GetMapping("/client-packages")
    @Operation(
            operationId = "listClientPackages",
            summary = "Listar os pacotes vendidos",
            description = "Os ativos começam pelo que vence antes. Com um cliente, inclui os vendidos em outras "
                    + "unidades")
    public PageResponse<ClientPackageDtos.Response> list(
            @RequestParam(required = false) UUID unitId,
            @RequestParam(required = false) UUID clientId,
            @RequestParam(required = false) PackageStatus status,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return packages.list(new ClientPackageFilter(unitId, clientId, status), page, size);
    }

    @GetMapping("/client-packages/coverage")
    @Operation(
            operationId = "getPackageCoverage",
            summary = "Ver as sessões de pacote que cobrem um agendamento",
            description = "Antes da chegada do cliente é uma previsão. Depois, o que foi usado")
    public List<ClientPackageDtos.CoverageResponse> getCoverage(@RequestParam UUID appointmentId) {
        return coverage.preview(appointmentId);
    }

    @GetMapping("/client-packages/{id}")
    @Operation(operationId = "getClientPackage", summary = "Ver um pacote vendido e as sessões usadas")
    public ClientPackageDtos.DetailsResponse get(@PathVariable UUID id) {
        return packages.get(id);
    }

    @PostMapping("/client-packages")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
            operationId = "sellPackage",
            summary = "Vender um pacote da unidade",
            description = "Abre uma conta, em que os pagamentos são registrados")
    public ClientPackageDtos.DetailsResponse sell(@Valid @RequestBody ClientPackageDtos.SellRequest request) {
        return packages.sell(request);
    }

    @PostMapping("/client-packages/{id}/extension")
    @Operation(operationId = "extendPackage", summary = "Prorrogar a validade de um pacote")
    public ClientPackageDtos.DetailsResponse extend(
            @PathVariable UUID id, @Valid @RequestBody ClientPackageDtos.ExtendRequest request) {
        return packages.extend(id, request);
    }

    @PostMapping("/client-packages/{id}/cancellation")
    @Operation(
            operationId = "cancelPackage",
            summary = "Cancelar um pacote",
            description = "O cliente paga só as sessões usadas, e o que passou disso vira crédito")
    public ClientPackageDtos.DetailsResponse cancel(
            @PathVariable UUID id, @Valid @RequestBody ClientPackageDtos.CancelRequest request) {
        return packages.cancel(id, request);
    }
}
