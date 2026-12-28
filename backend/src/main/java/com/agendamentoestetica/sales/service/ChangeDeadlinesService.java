package com.agendamentoestetica.sales.service;

import com.agendamentoestetica.sales.entity.Deposit;
import com.agendamentoestetica.sales.entity.DepositPolicy;
import com.agendamentoestetica.sales.enums.DepositStatus;
import com.agendamentoestetica.sales.repository.DepositPolicyRepository;
import com.agendamentoestetica.sales.repository.DepositRepository;
import com.agendamentoestetica.scheduling.BookedAppointments.BookedAppointment;
import com.agendamentoestetica.scheduling.ChangeDeadlines;
import java.time.Duration;
import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** O prazo é o mesmo em que o sinal volta como crédito. Com sinal pago, vale a regra do dia em que ele foi recebido. */
@Service
@Transactional(readOnly = true)
public class ChangeDeadlinesService implements ChangeDeadlines {

    private final DepositPolicyRepository policies;
    private final DepositRepository deposits;

    public ChangeDeadlinesService(DepositPolicyRepository policies, DepositRepository deposits) {
        this.policies = policies;
        this.deposits = deposits;
    }

    @Override
    public Map<UUID, Integer> findNoticeHours(Collection<UUID> unitIds) {
        Map<UUID, Integer> hours = new HashMap<>();
        unitIds.forEach(id -> hours.put(id, DepositPolicy.DEFAULT_NOTICE_HOURS));
        policies.findAllById(unitIds).forEach(policy -> hours.put(policy.getUnitId(), policy.getNoticeHours()));
        return hours;
    }

    @Override
    public Map<UUID, Instant> find(Collection<BookedAppointment> appointments) {
        Map<UUID, Integer> hours = findNoticeHours(
                appointments.stream().map(BookedAppointment::unitId).collect(Collectors.toSet()));
        Map<UUID, List<Deposit>> held = deposits
                .findByAppointmentIdInAndStatus(
                        appointments.stream().map(BookedAppointment::id).toList(), DepositStatus.HELD)
                .stream()
                .collect(Collectors.groupingBy(Deposit::getAppointmentId));
        return appointments.stream()
                .collect(Collectors.toMap(BookedAppointment::id, appointment -> held
                        .getOrDefault(appointment.id(), List.of())
                        .stream()
                        .map(deposit -> deposit.getCancellableUntil(appointment.startsAt()))
                        .min(Instant::compareTo)
                        .orElseGet(() -> appointment
                                .startsAt()
                                .minus(Duration.ofHours(hours.get(appointment.unitId()))))));
    }
}
