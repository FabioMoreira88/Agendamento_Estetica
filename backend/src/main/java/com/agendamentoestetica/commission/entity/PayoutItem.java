package com.agendamentoestetica.commission.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import java.math.BigDecimal;
import java.util.UUID;

/** Quanto um pagamento acertou de uma comissão. Negativo quando descontou um estorno. */
@Embeddable
public record PayoutItem(
        @Column(nullable = false) UUID commissionId, @Column(nullable = false) BigDecimal amount) {}
