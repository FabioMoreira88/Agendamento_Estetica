package com.agendamentoestetica.sales;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Conta de um atendimento ou de um pacote.
 *
 * @param appointmentId nulo na conta de um pacote
 * @param packageId nulo na conta de um atendimento
 * @param total soma dos serviços, já com desconto e sem o que foi cancelado
 * @param paid quanto o cliente pagou, sem o que foi estornado
 */
public record ChargedSale(
        UUID id,
        UUID unitId,
        UUID appointmentId,
        UUID packageId,
        BigDecimal total,
        BigDecimal paid,
        List<ChargedService> services) {

    /**
     * @param professionalId nulo na conta de um pacote
     * @param price preço com desconto
     */
    public record ChargedService(
            UUID itemId, UUID serviceId, UUID professionalId, String description, BigDecimal price) {}
}
