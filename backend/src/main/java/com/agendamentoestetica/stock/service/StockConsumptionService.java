package com.agendamentoestetica.stock.service;

import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.scheduling.BookedAppointments;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.stock.entity.ServiceProduct;
import com.agendamentoestetica.stock.entity.StockBalance;
import com.agendamentoestetica.stock.entity.StockLot;
import com.agendamentoestetica.stock.entity.StockOperation;
import com.agendamentoestetica.stock.repository.ServiceProductRepository;
import com.agendamentoestetica.stock.repository.StockMovementRepository;
import com.agendamentoestetica.stock.repository.StockOperationRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Baixa os produtos dos serviços quando o atendimento é concluído. */
@Service
public class StockConsumptionService {

    private final ServiceProductRepository consumption;
    private final StockOperationRepository operations;
    private final StockMovementRepository movements;
    private final StockBook book;
    private final BookedAppointments appointments;
    private final UnitDirectory units;

    public StockConsumptionService(
            ServiceProductRepository consumption,
            StockOperationRepository operations,
            StockMovementRepository movements,
            StockBook book,
            BookedAppointments appointments,
            UnitDirectory units) {
        this.consumption = consumption;
        this.operations = operations;
        this.movements = movements;
        this.book = book;
        this.appointments = appointments;
        this.units = units;
    }

    /** A falta de saldo não impede a conclusão: o serviço já foi feito, e o saldo negativo avisa a gerência. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void consume(UUID appointmentId, UUID unitId) {
        List<UUID> serviceIds = appointments.find(appointmentId).orElseThrow().serviceIds();
        Map<UUID, Long> times =
                serviceIds.stream().collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
        List<ServiceProduct> used = consumption.findByServices(times.keySet()).stream()
                .filter(item -> item.getProduct().isActive())
                .toList();
        if (used.isEmpty()) {
            return;
        }
        Map<UUID, StockBalance> balances = book.lock(
                unitId,
                used.stream().map(item -> item.getProduct().getId()).collect(Collectors.toSet()));
        LocalDate today = LocalDate.now(
                ZoneId.of(units.findByIds(List.of(unitId)).getFirst().timeZone()));
        StockOperation operation = operations.save(StockOperation.consumption(
                unitId, appointmentId, today, CurrentUser.id().orElseThrow()));
        for (ServiceProduct item : used) {
            take(
                    operation,
                    balances.get(item.getProduct().getId()),
                    item.getServiceId(),
                    item.getQuantity().multiply(BigDecimal.valueOf(times.get(item.getServiceId()))),
                    today);
        }
    }

    /** Usa primeiro o lote que vence antes. Um lote vencido fica no saldo até a baixa como perda. */
    private void take(
            StockOperation operation, StockBalance balance, UUID serviceId, BigDecimal needed, LocalDate today) {
        BigDecimal missing = needed;
        for (StockLot lot : book.findLots(balance)) {
            if (missing.signum() == 0) {
                return;
            }
            if (!lot.getExpiresOn().isBefore(today)) {
                BigDecimal taken = missing.min(lot.getQuantity());
                movements.saveAndFlush(balance.change(operation, lot, serviceId, taken.negate()));
                missing = missing.subtract(taken);
            }
        }
        if (missing.signum() > 0) {
            movements.saveAndFlush(balance.change(operation, null, serviceId, missing.negate()));
        }
    }
}
