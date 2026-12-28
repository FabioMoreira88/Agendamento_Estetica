package com.agendamentoestetica.sales.controller;

import com.agendamentoestetica.sales.dto.OwnSaleDtos;
import com.agendamentoestetica.sales.service.OwnSaleService;
import com.agendamentoestetica.shared.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/me")
@Tag(name = "Área do cliente")
public class OwnSaleController {

    private final OwnSaleService sales;

    public OwnSaleController(OwnSaleService sales) {
        this.sales = sales;
    }

    @GetMapping("/sales")
    @Operation(operationId = "listMySales", summary = "Ver as próprias contas e pagamentos, das mais novas às antigas")
    public PageResponse<OwnSaleDtos.Response> list(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return sales.list(page, size);
    }

    @GetMapping("/balance")
    @Operation(operationId = "getMyBalance", summary = "Ver quanto falta pagar, o crédito e os sinais guardados")
    public OwnSaleDtos.BalanceResponse balance() {
        return sales.balance();
    }
}
