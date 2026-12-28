package com.agendamentoestetica.scheduling.dto;

import com.agendamentoestetica.catalog.BookableService;
import com.agendamentoestetica.scheduling.entity.AppointmentItem;
import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

/**
 * Serviço a encaixar na agenda, com os valores que valerão para o agendamento.
 *
 * @param professionalId nulo quando qualquer profissional serve
 */
public record RequestedService(
        UUID serviceId,
        String name,
        int durationMinutes,
        int bufferMinutes,
        BigDecimal price,
        Set<UUID> resourceTypeIds,
        UUID professionalId) {

    public static RequestedService of(BookableService service, UUID professionalId) {
        return new RequestedService(
                service.id(),
                service.name(),
                service.durationMinutes(),
                service.bufferMinutes(),
                service.price(),
                service.resourceTypeIds(),
                professionalId);
    }

    /** Quem já marcou mantém o preço e a duração do momento da marcação. */
    public static RequestedService of(BookableService service, UUID professionalId, AppointmentItem booked) {
        return new RequestedService(
                service.id(),
                service.name(),
                booked.getDurationMinutes(),
                booked.getBufferMinutes(),
                booked.getPrice(),
                service.resourceTypeIds(),
                professionalId);
    }
}
