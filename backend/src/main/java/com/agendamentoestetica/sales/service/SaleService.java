package com.agendamentoestetica.sales.service;

import com.agendamentoestetica.audit.AuditChanges;
import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.sales.MoneyMoved;
import com.agendamentoestetica.sales.SaleChanged;
import com.agendamentoestetica.sales.dto.SaleDtos;
import com.agendamentoestetica.sales.entity.Payment;
import com.agendamentoestetica.sales.entity.Refund;
import com.agendamentoestetica.sales.entity.Sale;
import com.agendamentoestetica.sales.entity.SaleItem;
import com.agendamentoestetica.sales.enums.PaymentMethod;
import com.agendamentoestetica.sales.mapper.SaleMapper;
import com.agendamentoestetica.sales.repository.SaleRepository;
import com.agendamentoestetica.sales.specification.SaleFilter;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.UnitScope;
import com.agendamentoestetica.shared.dto.PageResponse;
import com.agendamentoestetica.shared.exception.ApiException;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SaleService {

    public static final String ENTITY_TYPE = "sale";
    private static final String READ = "sale:read";
    private static final String DISCOUNT = "sale:discount";
    private static final String REGISTER = "payment:register";
    private static final String REFUND = "payment:refund";

    private final SaleRepository sales;
    private final SaleMapper mapper;
    private final ClientCreditService credits;
    private final UnitDirectory units;
    private final AuditTrail audit;
    private final ApplicationEventPublisher events;

    public SaleService(
            SaleRepository sales,
            SaleMapper mapper,
            ClientCreditService credits,
            UnitDirectory units,
            AuditTrail audit,
            ApplicationEventPublisher events) {
        this.sales = sales;
        this.mapper = mapper;
        this.credits = credits;
        this.units = units;
        this.audit = audit;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public PageResponse<SaleDtos.Response> list(SaleFilter filter, int page, int size) {
        UnitScope scope = CurrentUser.requireScope(READ);
        Page<Sale> found = sales.findAll(
                filter.toSpecification(scope, units.findAll()),
                PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt", "id")));
        Map<UUID, SaleDtos.Response> responses = mapper.toResponses(found.getContent());
        return PageResponse.of(found, sale -> responses.get(sale.getId()));
    }

    @Transactional(readOnly = true)
    public SaleDtos.DetailsResponse get(UUID id) {
        UnitScope scope = CurrentUser.requireScope(READ);
        return mapper.toDetails(sales.findById(id)
                .filter(sale -> scope.includes(sale.getUnitId()))
                .orElseThrow(SaleService::notFound));
    }

    @Transactional
    public SaleDtos.DetailsResponse changeDiscounts(UUID id, SaleDtos.DiscountRequest request) {
        Sale sale = requireForChange(id, DISCOUNT);
        sale.requireVersion(request.version());
        Set<UUID> known = sale.getItems().stream().map(SaleItem::getId).collect(Collectors.toSet());
        Map<UUID, BigDecimal> discounts = new HashMap<>();
        for (SaleDtos.ItemDiscount discount : request.discounts()) {
            if (!known.contains(discount.itemId())
                    || discounts.put(discount.itemId(), PaymentInput.money(discount.amount())) != null) {
                throw ApiException.invalid("Informe um desconto para cada serviço desta conta.");
            }
        }
        String reason = PaymentInput.optional(request.reason());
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
        events.publishEvent(new SaleChanged(SaleMapper.toCharged(sale)));
        return mapper.toDetails(sale);
    }

    @Transactional
    public SaleDtos.DetailsResponse pay(UUID id, SaleDtos.PaymentRequest request) {
        Sale sale = requireForChange(id, REGISTER);
        BigDecimal amount = PaymentInput.money(request.amount());
        int installments = PaymentInput.installments(request.method(), request.installments());
        String authorizationCode = PaymentInput.authorizationCode(request.authorizationCode());
        if (request.method() == PaymentMethod.DEPOSIT) {
            throw ApiException.invalid("O sinal entra na conta sozinho, na chegada do cliente.");
        }
        for (Payment previous : sale.getPayments()) {
            if (previous.getRequestId().equals(request.requestId())) {
                boolean same = previous.getMethod() == request.method()
                        && previous.getAmount().compareTo(amount) == 0
                        && previous.getInstallments() == installments;
                return repeated(sale, same);
            }
        }
        Payment payment = new Payment(
                request.requestId(),
                request.method(),
                amount,
                installments,
                authorizationCode,
                CurrentUser.id().orElseThrow());
        sale.receive(payment);
        flushNewRequest();
        if (request.method() == PaymentMethod.CLIENT_CREDIT) {
            credits.spend(sale, payment);
        } else {
            events.publishEvent(new MoneyMoved(
                    MoneyMoved.Cause.SALE_PAYMENT,
                    sale.getUnitId(),
                    sale.getClientId(),
                    payment.getId(),
                    sale.getId(),
                    request.method(),
                    amount,
                    installments,
                    authorizationCode,
                    null));
        }
        events.publishEvent(new SaleChanged(SaleMapper.toCharged(sale)));
        record("sale.payment_registered", sale, amounts(request.method(), amount));
        return mapper.toDetails(sale);
    }

    @Transactional
    public SaleDtos.DetailsResponse refund(UUID id, UUID paymentId, SaleDtos.RefundRequest request) {
        Sale sale = requireForChange(id, REFUND);
        Payment payment = sale.getPayments().stream()
                .filter(candidate -> candidate.getId().equals(paymentId))
                .findFirst()
                .orElseThrow(() -> ApiException.notFound("Pagamento não encontrado."));
        BigDecimal amount = PaymentInput.money(request.amount());
        for (Refund previous : payment.getRefunds()) {
            if (previous.getRequestId().equals(request.requestId())) {
                return repeated(sale, previous.getAmount().compareTo(amount) == 0);
            }
        }
        Refund refund = new Refund(
                request.requestId(),
                amount,
                request.reason().strip(),
                CurrentUser.id().orElseThrow(),
                !payment.getMethod().movesMoney());
        sale.refund(payment, refund);
        flushNewRequest();
        if (!refund.isCredited()) {
            events.publishEvent(new MoneyMoved(
                    MoneyMoved.Cause.SALE_REFUND,
                    sale.getUnitId(),
                    sale.getClientId(),
                    refund.getId(),
                    sale.getId(),
                    payment.getMethod(),
                    amount.negate(),
                    1,
                    null,
                    payment.getId()));
        } else {
            credits.returnFromSale(sale, payment, amount, request.reason().strip());
        }
        events.publishEvent(new SaleChanged(SaleMapper.toCharged(sale)));
        record("sale.payment_refunded", sale, amounts(payment.getMethod(), amount));
        return mapper.toDetails(sale);
    }

    /** O mesmo pedido enviado de novo, por falha na conexão ou clique duplo, recebe a resposta sem registrar nada. */
    private SaleDtos.DetailsResponse repeated(Sale sale, boolean same) {
        if (!same) {
            throw PaymentInput.reusedRequest();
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

    private static ApiException notFound() {
        return ApiException.notFound("Conta não encontrada.");
    }
}
