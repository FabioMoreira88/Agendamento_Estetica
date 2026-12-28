package com.agendamentoestetica.sales.internal;

import com.agendamentoestetica.audit.AuditChanges;
import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.shared.ApiException;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.PageResponse;
import com.agendamentoestetica.shared.UnitScope;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class SaleService {

    static final String ENTITY_TYPE = "sale";
    private static final String READ = "sale:read";
    private static final String DISCOUNT = "sale:discount";
    private static final String REGISTER = "payment:register";
    private static final String REFUND = "payment:refund";

    private final SaleRepository sales;
    private final SaleMapper mapper;
    private final UnitDirectory units;
    private final AuditTrail audit;

    SaleService(SaleRepository sales, SaleMapper mapper, UnitDirectory units, AuditTrail audit) {
        this.sales = sales;
        this.mapper = mapper;
        this.units = units;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    PageResponse<SaleDtos.Response> list(SaleFilter filter, int page, int size) {
        UnitScope scope = CurrentUser.requireScope(READ);
        Page<Sale> found = sales.findAll(
                filter.toSpecification(scope, units.findAll()),
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt", "id")));
        Map<UUID, SaleDtos.Response> responses = mapper.toResponses(found.getContent());
        return PageResponse.of(found, sale -> responses.get(sale.getId()));
    }

    @Transactional(readOnly = true)
    SaleDtos.DetailsResponse get(UUID id) {
        UnitScope scope = CurrentUser.requireScope(READ);
        return mapper.toDetails(sales.findById(id)
                .filter(sale -> scope.includes(sale.getUnitId()))
                .orElseThrow(SaleService::notFound));
    }

    @Transactional
    SaleDtos.DetailsResponse changeDiscounts(UUID id, SaleDtos.DiscountRequest request) {
        Sale sale = requireForChange(id, DISCOUNT);
        sale.requireVersion(request.version());
        Set<UUID> known = sale.getItems().stream().map(SaleItem::getId).collect(Collectors.toSet());
        Map<UUID, BigDecimal> discounts = new HashMap<>();
        for (SaleDtos.ItemDiscount discount : request.discounts()) {
            if (!known.contains(discount.itemId())
                    || discounts.put(discount.itemId(), money(discount.amount())) != null) {
                throw ApiException.invalid("Informe um desconto para cada serviço desta conta.");
            }
        }
        String reason = optional(request.reason());
        if (reason == null && discounts.values().stream().anyMatch(amount -> amount.signum() > 0)) {
            throw ApiException.invalid("Informe o motivo do desconto.");
        }
        Map<String, Object> before = state(sale);
        sale.changeDiscounts(discounts, reason);
        Map<String, AuditEntry.Change> changes = AuditChanges.between(before, state(sale));
        if (!changes.isEmpty()) {
            record("sale.discounted", sale, changes);
        }
        sales.flush();
        return mapper.toDetails(sale);
    }

    @Transactional
    SaleDtos.DetailsResponse pay(UUID id, SaleDtos.PaymentRequest request) {
        Sale sale = requireForChange(id, REGISTER);
        BigDecimal amount = money(request.amount());
        int installments = request.installments() == null ? 1 : request.installments();
        if (installments > 1 && !request.method().allowsInstallments()) {
            throw ApiException.invalid("Só o cartão de crédito pode ser parcelado.");
        }
        String authorizationCode = optional(request.authorizationCode());
        if (authorizationCode != null && looksLikeCardNumber(authorizationCode)) {
            throw ApiException.invalid("Não informe o número do cartão. Use o código que aparece no comprovante.");
        }
        for (Payment payment : sale.getPayments()) {
            if (payment.getRequestId().equals(request.requestId())) {
                boolean same = payment.getMethod() == request.method()
                        && payment.getAmount().compareTo(amount) == 0
                        && payment.getInstallments() == installments;
                return repeated(sale, same);
            }
        }
        sale.receive(new Payment(
                request.requestId(),
                request.method(),
                amount,
                installments,
                authorizationCode,
                CurrentUser.id().orElseThrow()));
        flushNewRequest();
        record("sale.payment_registered", sale, amounts(request.method(), amount));
        return mapper.toDetails(sale);
    }

    @Transactional
    SaleDtos.DetailsResponse refund(UUID id, UUID paymentId, SaleDtos.RefundRequest request) {
        Sale sale = requireForChange(id, REFUND);
        Payment payment = sale.getPayments().stream()
                .filter(candidate -> candidate.getId().equals(paymentId))
                .findFirst()
                .orElseThrow(() -> ApiException.notFound("Pagamento não encontrado."));
        BigDecimal amount = money(request.amount());
        for (Refund refund : payment.getRefunds()) {
            if (refund.getRequestId().equals(request.requestId())) {
                return repeated(sale, refund.getAmount().compareTo(amount) == 0);
            }
        }
        sale.refund(
                payment,
                new Refund(
                        request.requestId(),
                        amount,
                        request.reason().strip(),
                        CurrentUser.id().orElseThrow()));
        flushNewRequest();
        record("sale.payment_refunded", sale, amounts(payment.getMethod(), amount));
        return mapper.toDetails(sale);
    }

    /** O mesmo pedido enviado de novo, por falha na conexão ou clique duplo, recebe a resposta sem registrar nada. */
    private SaleDtos.DetailsResponse repeated(Sale sale, boolean same) {
        if (!same) {
            throw ApiException.conflict("Este pedido já foi usado com outros valores.");
        }
        return mapper.toDetails(sale);
    }

    private void flushNewRequest() {
        try {
            sales.flush();
        } catch (DataIntegrityViolationException ex) {
            throw ApiException.conflict("Este pedido já foi usado em outro lançamento.");
        }
    }

    private Sale requireForChange(UUID id, String permission) {
        UnitScope scope = CurrentUser.requireScope(permission);
        return sales.findForChange(id)
                .filter(sale -> scope.includes(sale.getUnitId()))
                .orElseThrow(SaleService::notFound);
    }

    private void record(String action, Sale sale, Map<String, AuditEntry.Change> changes) {
        audit.record(new AuditEntry(action, ENTITY_TYPE, sale.getId(), sale.getUnitId(), changes));
    }

    /** Sem os motivos, que podem falar da pessoa, porque a auditoria não se apaga. */
    private static Map<String, Object> state(Sale sale) {
        Map<String, Object> state = new LinkedHashMap<>();
        state.put("discount", sale.getDiscount());
        state.put("total", sale.getTotal());
        return state;
    }

    private static Map<String, AuditEntry.Change> amounts(PaymentMethod method, BigDecimal amount) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("paymentMethod", method);
        values.put("amount", amount);
        return AuditChanges.created(values);
    }

    /** A validação do pedido já garante no máximo duas casas. */
    private static BigDecimal money(BigDecimal value) {
        return value.setScale(2, RoundingMode.UNNECESSARY);
    }

    /** Os cartões têm de 13 a 19 dígitos. O sistema nunca guarda o número deles. */
    private static boolean looksLikeCardNumber(String code) {
        return code.replaceAll("[\\s.-]", "").matches("\\d{13,19}");
    }

    private static String optional(String text) {
        return text == null || text.isBlank() ? null : text.strip();
    }

    private static ApiException notFound() {
        return ApiException.notFound("Conta não encontrada.");
    }
}
