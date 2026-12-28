package com.agendamentoestetica.sales.service;

import com.agendamentoestetica.audit.AuditChanges;
import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.identity.UserDirectory;
import com.agendamentoestetica.identity.UserSummary;
import com.agendamentoestetica.sales.MoneyMoved;
import com.agendamentoestetica.sales.dto.DepositDtos;
import com.agendamentoestetica.sales.entity.Deposit;
import com.agendamentoestetica.sales.entity.DepositPolicy;
import com.agendamentoestetica.sales.entity.Payment;
import com.agendamentoestetica.sales.entity.Sale;
import com.agendamentoestetica.sales.enums.DepositStatus;
import com.agendamentoestetica.sales.enums.PaymentMethod;
import com.agendamentoestetica.sales.repository.DepositPolicyRepository;
import com.agendamentoestetica.sales.repository.DepositRepository;
import com.agendamentoestetica.scheduling.AppointmentReleased;
import com.agendamentoestetica.scheduling.BookedAppointments;
import com.agendamentoestetica.scheduling.BookedAppointments.BookedAppointment;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.UnitScope;
import com.agendamentoestetica.shared.exception.ApiException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Recebe o sinal e decide o destino dele quando o atendimento acontece, é cancelado ou o cliente falta. */
@Service
public class DepositService {

    private static final String READ = "sale:read";
    private static final String REGISTER = "payment:register";
    private static final String REFUND = "payment:refund";

    private final DepositRepository deposits;
    private final DepositPolicyRepository policies;
    private final ClientCreditService credits;
    private final BookedAppointments appointments;
    private final UserDirectory users;
    private final AuditTrail audit;
    private final ApplicationEventPublisher events;

    public DepositService(
            DepositRepository deposits,
            DepositPolicyRepository policies,
            ClientCreditService credits,
            BookedAppointments appointments,
            UserDirectory users,
            AuditTrail audit,
            ApplicationEventPublisher events) {
        this.deposits = deposits;
        this.policies = policies;
        this.credits = credits;
        this.appointments = appointments;
        this.users = users;
        this.audit = audit;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public List<DepositDtos.Response> list(UUID appointmentId) {
        UnitScope scope = CurrentUser.requireScope(READ);
        return toResponses(appointments
                .find(appointmentId)
                .filter(appointment -> scope.includes(appointment.unitId()))
                .orElseThrow(DepositService::appointmentNotFound));
    }

    @Transactional
    public List<DepositDtos.Response> register(DepositDtos.RegisterRequest request) {
        UnitScope scope = CurrentUser.requireScope(REGISTER);
        BookedAppointment appointment = appointments
                .findForChange(request.appointmentId())
                .filter(found -> scope.includes(found.unitId()))
                .orElseThrow(DepositService::appointmentNotFound);
        PaymentInput.requireMoney(request.method());
        BigDecimal amount = PaymentInput.money(request.amount());
        int installments = PaymentInput.installments(request.method(), request.installments());
        String authorizationCode = PaymentInput.authorizationCode(request.authorizationCode());

        Deposit previous = deposits.findByRequestId(request.requestId()).orElse(null);
        if (previous != null) {
            if (!previous.getAppointmentId().equals(appointment.id())
                    || previous.getMethod() != request.method()
                    || previous.getAmount().compareTo(amount) != 0
                    || previous.getInstallments() != installments) {
                throw PaymentInput.reusedRequest();
            }
            return toResponses(appointment);
        }
        if (!appointment.open()) {
            throw ApiException.conflict("O sinal só pode ser recebido antes da chegada do cliente.");
        }
        BigDecimal held = deposits.findHeldForChange(appointment.id()).stream()
                .map(Deposit::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (held.add(amount).compareTo(appointment.totalPrice()) > 0) {
            throw ApiException.conflict("O sinal não pode passar do total do atendimento.");
        }
        Deposit deposit = new Deposit(
                appointment.unitId(),
                appointment.clientId(),
                appointment.id(),
                request.requestId(),
                request.method(),
                amount,
                installments,
                authorizationCode,
                policies.findById(appointment.unitId())
                        .map(DepositPolicy::getNoticeHours)
                        .orElse(DepositPolicy.DEFAULT_NOTICE_HOURS),
                CurrentUser.id().orElseThrow());
        try {
            deposits.saveAndFlush(deposit);
        } catch (DataIntegrityViolationException ex) {
            // O mesmo código foi usado ao mesmo tempo em outro agendamento.
            throw PaymentInput.reusedRequest();
        }
        events.publishEvent(new MoneyMoved(
                MoneyMoved.Cause.DEPOSIT,
                deposit.getUnitId(),
                deposit.getClientId(),
                deposit.getId(),
                appointment.id(),
                deposit.getMethod(),
                amount,
                installments,
                authorizationCode,
                null));
        record("appointment.deposit_registered", deposit);
        return toResponses(appointment);
    }

    /** Exceção da gerência: o sinal guardado ou retido vira crédito, seja qual for o prazo. */
    @Transactional
    public List<DepositDtos.Response> credit(UUID id, DepositDtos.CreditRequest request) {
        UnitScope scope = CurrentUser.requireScope(REFUND);
        Deposit deposit = deposits.findForChange(id)
                .filter(found -> scope.includes(found.getUnitId()))
                .orElseThrow(() -> ApiException.notFound("Sinal não encontrado."));
        if (deposit.getStatus() != DepositStatus.HELD && deposit.getStatus() != DepositStatus.KEPT) {
            throw ApiException.conflict("Este sinal já entrou na conta ou já virou crédito.");
        }
        release(deposit, request.reason().strip());
        deposits.flush();
        return toResponses(appointments.find(deposit.getAppointmentId()).orElseThrow());
    }

    /** Na chegada, o sinal vira pagamento. O que passar do total, porque os serviços mudaram, vira crédito. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void applyTo(Sale sale) {
        UUID actorId = CurrentUser.id().orElseThrow();
        for (Deposit deposit : deposits.findHeldForChange(sale.getAppointmentId())) {
            BigDecimal used = deposit.getAmount().min(sale.getBalance());
            BigDecimal excess = deposit.getAmount().subtract(used);
            if (used.signum() > 0) {
                sale.receive(new Payment(deposit.getId(), PaymentMethod.DEPOSIT, used, 1, null, actorId));
                deposit.settle(DepositStatus.APPLIED, actorId, null);
            } else {
                deposit.settle(DepositStatus.CREDITED, actorId, null);
            }
            if (excess.signum() > 0) {
                credits.addFromDeposit(deposit, excess, null);
            }
        }
    }

    /** O atendimento não tem o que cobrar, porque um pacote cobre tudo. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void creditUnused(UUID appointmentId) {
        for (Deposit deposit : deposits.findHeldForChange(appointmentId)) {
            release(deposit, null);
        }
    }

    @EventListener
    @Transactional(propagation = Propagation.MANDATORY)
    public void settle(AppointmentReleased release) {
        Instant now = Instant.now();
        for (Deposit deposit : deposits.findHeldForChange(release.appointmentId())) {
            boolean returns =
                    switch (release.cause()) {
                        case ESTABLISHMENT_CANCELLED -> true;
                        case CLIENT_CANCELLED -> !now.isAfter(deposit.getCancellableUntil(release.startsAt()));
                        case NO_SHOW -> false;
                    };
            if (returns) {
                release(deposit, null);
            } else {
                deposit.settle(DepositStatus.KEPT, CurrentUser.id().orElseThrow(), null);
                record("appointment.deposit_kept", deposit);
            }
        }
    }

    private void release(Deposit deposit, String reason) {
        deposit.settle(DepositStatus.CREDITED, CurrentUser.id().orElseThrow(), reason);
        credits.addFromDeposit(deposit, deposit.getAmount(), reason);
        record("appointment.deposit_credited", deposit);
    }

    private void record(String action, Deposit deposit) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("paymentMethod", deposit.getMethod());
        values.put("amount", deposit.getAmount());
        audit.record(new AuditEntry(
                action,
                "appointment",
                deposit.getAppointmentId(),
                deposit.getUnitId(),
                AuditChanges.created(values)));
    }

    private List<DepositDtos.Response> toResponses(BookedAppointment appointment) {
        List<Deposit> found = deposits.findByAppointmentIdOrderByReceivedAtAscIdAsc(appointment.id());
        Map<UUID, String> names =
                users.findByIds(found.stream().map(Deposit::getReceivedBy).collect(Collectors.toSet())).stream()
                        .collect(Collectors.toMap(UserSummary::id, UserSummary::name));
        Instant now = Instant.now();
        return found.stream()
                .map(deposit -> {
                    Instant until = deposit.getCancellableUntil(appointment.startsAt());
                    return new DepositDtos.Response(
                            deposit.getId(),
                            deposit.getMethod(),
                            deposit.getAmount(),
                            deposit.getInstallments(),
                            deposit.getAuthorizationCode(),
                            deposit.getReceivedAt(),
                            names.get(deposit.getReceivedBy()),
                            deposit.getStatus(),
                            deposit.getSettleReason(),
                            until,
                            !now.isAfter(until));
                })
                .toList();
    }

    private static ApiException appointmentNotFound() {
        return ApiException.notFound("Agendamento não encontrado.");
    }
}
