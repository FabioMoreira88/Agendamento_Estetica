package com.agendamentoestetica.sales.controller;

import com.agendamentoestetica.sales.dto.SaleDtos;
import com.agendamentoestetica.sales.service.SaleService;
import com.agendamentoestetica.sales.specification.SaleFilter;
import com.agendamentoestetica.shared.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.LocalDate;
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

/** As permissões dependem da unidade da conta, então são conferidas em {@link SaleService}. */
@RestController
@RequestMapping("/api/v1/sales")
@Tag(name = "Contas e pagamentos")
public class SaleController {

    private final SaleService sales;

    public SaleController(SaleService sales) {
        this.sales = sales;
    }

    @GetMapping
    @Operation(operationId = "listSales", summary = "Listar contas, das mais novas para as mais antigas")
    public PageResponse<SaleDtos.Response> list(
            @RequestParam(required = false) UUID unitId,
            @RequestParam(required = false) UUID clientId,
            @RequestParam(required = false) UUID appointmentId,
            @Parameter(description = "Verdadeiro para as quitadas, falso para as que têm valor a receber")
                    @RequestParam(required = false)
                    Boolean settled,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return sales.list(new SaleFilter(unitId, clientId, appointmentId, settled, from, to), page, size);
    }

    @GetMapping("/{id}")
    @Operation(operationId = "getSale", summary = "Ver uma conta, seus serviços e pagamentos")
    public SaleDtos.DetailsResponse get(@PathVariable UUID id) {
        return sales.get(id);
    }

    @PutMapping("/{id}/discounts")
    @Operation(operationId = "changeSaleDiscounts", summary = "Definir os descontos da conta")
    public SaleDtos.DetailsResponse changeDiscounts(
            @PathVariable UUID id, @Valid @RequestBody SaleDtos.DiscountRequest request) {
        return sales.changeDiscounts(id, request);
    }

    @PostMapping("/{id}/payments")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
            operationId = "registerPayment",
            summary = "Registrar um pagamento recebido",
            description = "Para combinar formas de pagamento, registre um pagamento para cada uma")
    public SaleDtos.DetailsResponse pay(@PathVariable UUID id, @Valid @RequestBody SaleDtos.PaymentRequest request) {
        return sales.pay(id, request);
    }

    @PostMapping("/{id}/payments/{paymentId}/refunds")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
            operationId = "refundPayment",
            summary = "Estornar um pagamento, inteiro ou em parte",
            description = "Só registra a devolução. O dinheiro é devolvido por quem atende, na forma do pagamento. "
                    + "Sinal e crédito voltam como crédito do cliente")
    public SaleDtos.DetailsResponse refund(
            @PathVariable UUID id,
            @PathVariable UUID paymentId,
            @Valid @RequestBody SaleDtos.RefundRequest request) {
        return sales.refund(id, paymentId, request);
    }
}
