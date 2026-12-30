package com.agendamentoestetica.packages.service;

import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.packages.dto.ClientPackageDtos;
import com.agendamentoestetica.packages.entity.ClientPackage;
import com.agendamentoestetica.packages.entity.PackageItem;
import com.agendamentoestetica.packages.entity.PackageSession;
import com.agendamentoestetica.packages.repository.ClientPackageRepository;
import com.agendamentoestetica.packages.repository.PackageSessionRepository;
import com.agendamentoestetica.sales.ChargedSale;
import com.agendamentoestetica.sales.PackageSales;
import com.agendamentoestetica.sales.SessionCoverage;
import com.agendamentoestetica.scheduling.BookedAppointments;
import com.agendamentoestetica.scheduling.ClientArrived;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.UnitScope;
import com.agendamentoestetica.shared.exception.ApiException;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Usa as sessões na chegada do cliente. A conta do pacote é sempre travada antes de o pacote ser lido, então duas
 * chegadas, um pagamento e um cancelamento ao mesmo tempo esperam um pelo outro.
 */
@Service
public class CoverageService implements SessionCoverage {

    private final ClientPackageRepository packages;
    private final PackageSessionRepository sessions;
    private final PackageSales sales;
    private final BookedAppointments appointments;
    private final UnitDirectory units;

    public CoverageService(
            ClientPackageRepository packages,
            PackageSessionRepository sessions,
            PackageSales sales,
            BookedAppointments appointments,
            UnitDirectory units) {
        this.packages = packages;
        this.sessions = sessions;
        this.sales = sales;
        this.appointments = appointments;
        this.units = units;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Set<Integer> cover(ClientArrived arrival) {
        List<UUID> serviceIds = arrival.services().stream()
                .map(ClientArrived.AttendedService::serviceId)
                .toList();
        LocalDate day = dayOf(arrival.unitId(), arrival.startsAt());
        List<UUID> candidates = packages.findUsable(arrival.unitId(), arrival.clientId(), day, serviceIds);
        if (candidates.isEmpty()) {
            return Set.of();
        }
        Map<UUID, ChargedSale> charged = new HashMap<>();
        for (UUID packageId : candidates) {
            charged.put(packageId, sales.findForChange(packageId).orElseThrow());
        }
        // Enquanto esperava, outra chegada ou um cancelamento pode ter mudado os pacotes.
        List<UUID> usable = packages.findUsable(arrival.unitId(), arrival.clientId(), day, serviceIds).stream()
                .filter(charged::containsKey)
                .toList();
        Set<Integer> covered = new HashSet<>();
        for (SessionPlan.Planned planned : SessionPlan.choose(serviceIds, packages.findAllById(usable))) {
            PackageSession session = new PackageSession(
                    planned.sold(),
                    planned.item(),
                    arrival.appointmentId(),
                    arrival.unitId(),
                    arrival.services().get(planned.position()).professionalId(),
                    day,
                    priceOf(charged.get(planned.sold().getId()), planned.item().getServiceId()));
            sessions.save(session);
            covered.add(planned.position());
        }
        packages.flush();
        return covered;
    }

    /** Antes da chegada, mostra o que seria usado se o cliente chegasse agora. Depois, o que foi usado. */
    @Transactional(readOnly = true)
    public List<ClientPackageDtos.CoverageResponse> preview(UUID appointmentId) {
        UnitScope scope = CurrentUser.requireScope(PackagePermissions.SELL);
        BookedAppointments.BookedAppointment appointment = appointments
                .find(appointmentId)
                .filter(found -> scope.includes(found.unitId()))
                .orElseThrow(() -> ApiException.notFound("Agendamento não encontrado."));
        if (!appointment.open()) {
            return findUsed(appointmentId);
        }
        List<UUID> usable = packages.findUsable(
                appointment.unitId(),
                appointment.clientId(),
                dayOf(appointment.unitId(), appointment.startsAt()),
                appointment.serviceIds());
        List<SessionPlan.Planned> plan =
                SessionPlan.choose(appointment.serviceIds(), packages.findAllById(usable));
        Map<UUID, BigDecimal> balances = balances(
                plan.stream().map(planned -> planned.sold().getId()).collect(Collectors.toSet()));
        return plan.stream()
                .map(planned -> toResponse(planned.sold(), planned.item(), planned.number(), false, balances))
                .toList();
    }

    private List<ClientPackageDtos.CoverageResponse> findUsed(UUID appointmentId) {
        List<PackageSession> used = sessions.findByAppointmentIdOrderByIdAsc(appointmentId);
        Map<UUID, ClientPackage> byId = packages
                .findAllById(used.stream().map(PackageSession::getPackageId).collect(Collectors.toSet()))
                .stream()
                .collect(Collectors.toMap(ClientPackage::getId, Function.identity()));
        Map<UUID, BigDecimal> balances = balances(byId.keySet());
        return used.stream()
                .map(session -> {
                    ClientPackage sold = byId.get(session.getPackageId());
                    PackageItem item = sold.getItems().stream()
                            .filter(candidate -> candidate.getId().equals(session.getItemId()))
                            .findFirst()
                            .orElseThrow();
                    return toResponse(sold, item, session.getNumber(), true, balances);
                })
                .toList();
    }

    private Map<UUID, BigDecimal> balances(Collection<UUID> packageIds) {
        return sales.findByPackages(packageIds).stream()
                .collect(Collectors.toMap(
                        ChargedSale::packageId, sale -> sale.total().subtract(sale.paid())));
    }

    private LocalDate dayOf(UUID unitId, Instant instant) {
        UnitSummary unit = units.findByIds(List.of(unitId)).getFirst();
        return LocalDate.ofInstant(instant, ZoneId.of(unit.timeZone()));
    }

    static BigDecimal priceOf(ChargedSale sale, UUID serviceId) {
        return sale.services().stream()
                .filter(service -> service.serviceId().equals(serviceId))
                .map(ChargedSale.ChargedService::price)
                .findFirst()
                .orElseThrow();
    }

    private static ClientPackageDtos.CoverageResponse toResponse(
            ClientPackage sold, PackageItem item, int number, boolean used, Map<UUID, BigDecimal> balances) {
        return new ClientPackageDtos.CoverageResponse(
                item.getServiceId(),
                sold.getId(),
                sold.getName(),
                number,
                item.getSessions(),
                sold.getExpiresOn(),
                used,
                balances.get(sold.getId()));
    }
}
