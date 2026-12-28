package com.agendamentoestetica.packages;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Sessão de pacote usada em um atendimento, com o que o cliente já pagou do pacote.
 *
 * @param value parte da sessão no preço do pacote
 * @param packageTotal total da conta do pacote, e {@code packagePaid} o que foi pago dela
 */
public record ChargedSession(
        UUID id,
        UUID unitId,
        UUID appointmentId,
        UUID serviceId,
        UUID professionalId,
        String description,
        BigDecimal value,
        BigDecimal packageTotal,
        BigDecimal packagePaid) {}
