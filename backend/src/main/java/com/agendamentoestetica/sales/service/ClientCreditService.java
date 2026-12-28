package com.agendamentoestetica.sales.service;

import com.agendamentoestetica.audit.AuditChanges;
import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.client.ClientDirectory;
import com.agendamentoestetica.identity.UserDirectory;
import com.agendamentoestetica.identity.UserSummary;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.sales.MoneyMoved;
import com.agendamentoestetica.sales.dto.DepositDtos;
import com.agendamentoestetica.sales.entity.CreditEntry;
import com.agendamentoestetica.sales.entity.Deposit;
import com.agendamentoestetica.sales.entity.Payment;
import com.agendamentoestetica.sales.entity.Sale;
import com.agendamentoestetica.sales.repository.CreditEntryRepository;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.exception.ApiException;
import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Crédito do cliente, que vale em todas as unidades. O saldo é a soma do extrato. */
@Service
public class ClientCreditService {

    private static final String READ = "sale:read";
    private static final String REFUND = "payment:refund";

    private final CreditEntryRepository entries;
    private final ClientDirectory clients;
    private final UnitDirectory units;
    private final UserDirectory users;
    private final AuditTrail audit;
    private final JdbcClient jdbc;
    private final ApplicationEventPublisher events;

    public ClientCreditService(
            CreditEntryRepository entries,
            ClientDirectory clients,
            UnitDirectory units,
            UserDirectory users,
            AuditTrail audit,
            JdbcClient jdbc,
            ApplicationEventPublisher events) {
        this.entries = entries;
        this.clients = clients;
        this.units = units;
        this.users = users;
        this.audit = audit;
        this.jdbc = jdbc;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public DepositDtos.CreditResponse get(UUID clientId) {
        CurrentUser.requireScope(READ);
        requireClient(clientId);
        return toResponse(clientId);
    }

    @Transactional
    public DepositDtos.CreditResponse payOut(UUID clientId, DepositDtos.PayoutRequest request) {
        if (!CurrentUser.requireScope(REFUND).includes(request.unitId())) {
            throw ApiException.forbidden("Você não tem permissão para devolver valores nesta unidade.");
        }
        requireClient(clientId);
        PaymentInput.requireMoney(request.method());
        BigDecimal amount = PaymentInput.money(request.amount());
        lock(clientId);
        Optional<CreditEntry> previous = entries.findByRequestId(request.requestId());
        if (previous.isPresent()) {
            CreditEntry entry = previous.get();
            if (!entry.getClientId().equals(clientId)
                    || !entry.getUnitId().equals(request.unitId())
                    || entry.getMethod() != request.method()
                    || entry.getAmount().negate().compareTo(amount) != 0) {
                throw PaymentInput.reusedRequest();
            }
            return toResponse(clientId);
        }
        requireBalance(clientId, amount);
        CreditEntry payout = entries.saveAndFlush(CreditEntry.payout(
                clientId,
                request.unitId(),
                request.requestId(),
                request.method(),
                amount,
                request.reason().strip(),
                CurrentUser.id().orElseThrow()));
        events.publishEvent(new MoneyMoved(
                MoneyMoved.Cause.CREDIT_PAYOUT,
                request.unitId(),
                clientId,
                payout.getId(),
                clientId,
                request.method(),
                payout.getAmount(),
                1,
                null,
                null));
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("paymentMethod", request.method());
        values.put("amount", amount);
        audit.record(new AuditEntry(
                "client.credit_paid_out", "client", clientId, request.unitId(), AuditChanges.created(values)));
        return toResponse(clientId);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void spend(Sale sale, Payment payment) {
        lock(sale.getClientId());
        requireBalance(sale.getClientId(), payment.getAmount());
        entries.save(CreditEntry.spentOn(sale, payment));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void returnFromSale(Sale sale, Payment payment, BigDecimal amount, String reason) {
        entries.save(CreditEntry.returnedFrom(
                sale, payment, amount, reason, CurrentUser.id().orElseThrow()));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void addFromDeposit(Deposit deposit, BigDecimal amount, String reason) {
        entries.save(CreditEntry.fromDeposit(
                deposit, amount, reason, CurrentUser.id().orElseThrow()));
    }

    /** Uma saída de cada vez por cliente, para que duas ao mesmo tempo não gastem o mesmo saldo. */
    private void lock(UUID clientId) {
        jdbc.sql("SELECT pg_advisory_xact_lock(hashtextextended(:key, 0))")
                .param("key", "credit:" + clientId)
                .query(row -> {});
    }

    private void requireBalance(UUID clientId, BigDecimal amount) {
        if (entries.findBalance(clientId).compareTo(amount) < 0) {
            throw ApiException.conflict("O cliente não tem crédito suficiente.");
        }
    }

    private void requireClient(UUID clientId) {
        if (clients.findByIds(List.of(clientId)).isEmpty()) {
            throw ApiException.notFound("Cliente não encontrado.");
        }
    }

    private DepositDtos.CreditResponse toResponse(UUID clientId) {
        List<CreditEntry> found = entries.findByClientIdOrderByOccurredAtDescIdDesc(clientId);
        Map<UUID, UnitSummary> unitsById =
                units.findByIds(found.stream().map(CreditEntry::getUnitId).collect(Collectors.toSet())).stream()
                        .collect(Collectors.toMap(UnitSummary::id, Function.identity()));
        Map<UUID, String> userNames =
                users.findByIds(found.stream().map(CreditEntry::getActorId).collect(Collectors.toSet())).stream()
                        .collect(Collectors.toMap(UserSummary::id, UserSummary::name));
        return new DepositDtos.CreditResponse(
                entries.findBalance(clientId),
                found.stream()
                        .map(entry -> new DepositDtos.CreditEntryResponse(
                                entry.getId(),
                                entry.getType(),
                                entry.getAmount(),
                                unitsById.get(entry.getUnitId()),
                                entry.getMethod(),
                                entry.getReason(),
                                entry.getOccurredAt(),
                                userNames.get(entry.getActorId())))
                        .toList());
    }
}
