package com.agendamentoestetica.scheduling;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * O cliente chegou, e os serviços do atendimento não mudam mais. É publicado dentro da transação do check-in: se quem
 * escuta falhar, o check-in também não é gravado.
 *
 * @param services na ordem em que são feitos
 */
public record ClientArrived(UUID appointmentId, UUID unitId, UUID clientId, List<AttendedService> services) {

    /** @param price preço combinado na marcação */
    public record AttendedService(UUID serviceId, UUID professionalId, BigDecimal price) {}
}
