package com.agendamentoestetica.sales;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

/**
 * Conta de um atendimento.
 *
 * @param total soma dos serviços, já com desconto
 * @param paid quanto o cliente pagou, sem o que foi estornado
 */
public record ChargedSale(
        UUID id, UUID unitId, UUID appointmentId, BigDecimal total, BigDecimal paid, List<ChargedService> services) {

    /** @param price preço com desconto */
    public record ChargedService(
            UUID itemId, UUID serviceId, UUID professionalId, String description, BigDecimal price) {}
}
