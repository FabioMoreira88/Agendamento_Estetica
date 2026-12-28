package com.agendamentoestetica.finance.controller;

import com.agendamentoestetica.finance.dto.ExpenseCategoryDtos;
import com.agendamentoestetica.finance.dto.PayableDtos;
import com.agendamentoestetica.finance.dto.SupplierDtos;
import com.agendamentoestetica.finance.enums.PayableStatus;
import com.agendamentoestetica.finance.service.ExpenseCategoryService;
import com.agendamentoestetica.finance.service.PayableService;
import com.agendamentoestetica.finance.service.SupplierService;
import com.agendamentoestetica.finance.specification.PayableFilter;
import com.agendamentoestetica.finance.specification.SupplierFilter;
import com.agendamentoestetica.shared.dto.PageResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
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
@Tag(name = "Contas a pagar")
public class PayableController {

    private final PayableService payables;
    private final SupplierService suppliers;
    private final ExpenseCategoryService categories;

    public PayableController(
            PayableService payables, SupplierService suppliers, ExpenseCategoryService categories) {
        this.payables = payables;
        this.suppliers = suppliers;
        this.categories = categories;
    }

    @GetMapping("/payables")
    @Operation(
            operationId = "listPayables",
            summary = "Listar as contas a pagar",
            description = "As em aberto começam pelo vencimento mais antigo. As demais, pelo mais novo")
    public PageResponse<PayableDtos.Response> list(
            @RequestParam(required = false) UUID unitId,
            @RequestParam(required = false) PayableStatus status,
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) UUID supplierId,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return payables.list(new PayableFilter(unitId, status, categoryId, supplierId, from, to), page, size);
    }

    @GetMapping("/payables/summary")
    @Operation(operationId = "getPayablesSummary", summary = "Somar o que está vencido e o que vence em breve")
    public PayableDtos.SummaryResponse summarize(@RequestParam(required = false) UUID unitId) {
        return payables.summarize(unitId);
    }

    @GetMapping("/payables/{id}")
    @Operation(operationId = "getPayable", summary = "Ver uma conta a pagar")
    public PayableDtos.Response get(@PathVariable UUID id) {
        return payables.get(id);
    }

    @PostMapping("/payables")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(
            operationId = "createPayable",
            summary = "Registrar uma despesa",
            description = "Com repetição, cria uma conta por mês e devolve a primeira")
    public PayableDtos.Response create(@Valid @RequestBody PayableDtos.CreateRequest request) {
        return payables.create(request);
    }

    @PutMapping("/payables/{id}")
    @Operation(operationId = "updatePayable", summary = "Editar uma conta em aberto")
    public PayableDtos.Response update(
            @PathVariable UUID id, @Valid @RequestBody PayableDtos.UpdateRequest request) {
        return payables.update(id, request);
    }

    @PostMapping("/payables/{id}/payment")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(operationId = "payPayable", summary = "Registrar o pagamento de uma conta")
    public PayableDtos.Response pay(@PathVariable UUID id, @Valid @RequestBody PayableDtos.PaymentRequest request) {
        return payables.pay(id, request);
    }

    @PostMapping("/payables/{id}/payment/reversal")
    @Operation(operationId = "reversePayablePayment", summary = "Desfazer o pagamento e reabrir a conta")
    public PayableDtos.Response reversePayment(
            @PathVariable UUID id, @Valid @RequestBody PayableDtos.ReversalRequest request) {
        return payables.reversePayment(id, request);
    }

    @PostMapping("/payables/{id}/cancellation")
    @Operation(operationId = "cancelPayable", summary = "Cancelar uma conta em aberto")
    public PayableDtos.Response cancel(
            @PathVariable UUID id, @Valid @RequestBody PayableDtos.CancellationRequest request) {
        return payables.cancel(id, request);
    }

    @GetMapping("/suppliers")
    @Operation(operationId = "listSuppliers", summary = "Listar fornecedores, por nome")
    public PageResponse<SupplierDtos.Response> listSuppliers(
            @RequestParam(required = false) @Size(max = 100) String search,
            @RequestParam(required = false) Boolean active,
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return suppliers.list(new SupplierFilter(search, active), page, size);
    }

    @PostMapping("/suppliers")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(operationId = "createSupplier", summary = "Cadastrar um fornecedor")
    public SupplierDtos.Response createSupplier(@Valid @RequestBody SupplierDtos.CreateRequest request) {
        return suppliers.create(request);
    }

    @PutMapping("/suppliers/{id}")
    @Operation(operationId = "updateSupplier", summary = "Editar ou desativar um fornecedor")
    public SupplierDtos.Response updateSupplier(
            @PathVariable UUID id, @Valid @RequestBody SupplierDtos.UpdateRequest request) {
        return suppliers.update(id, request);
    }

    @GetMapping("/expense-categories")
    @Operation(operationId = "listExpenseCategories", summary = "Listar as categorias de despesa, por nome")
    public List<ExpenseCategoryDtos.Response> listCategories() {
        return categories.list();
    }

    @PostMapping("/expense-categories")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(operationId = "createExpenseCategory", summary = "Criar uma categoria de despesa")
    public ExpenseCategoryDtos.Response createCategory(
            @Valid @RequestBody ExpenseCategoryDtos.CreateRequest request) {
        return categories.create(request);
    }

    @PutMapping("/expense-categories/{id}")
    @Operation(operationId = "updateExpenseCategory", summary = "Editar ou desativar uma categoria de despesa")
    public ExpenseCategoryDtos.Response updateCategory(
            @PathVariable UUID id, @Valid @RequestBody ExpenseCategoryDtos.UpdateRequest request) {
        return categories.update(id, request);
    }
}
