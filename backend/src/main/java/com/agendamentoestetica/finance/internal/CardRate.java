package com.agendamentoestetica.finance.internal;


import com.agendamentoestetica.sales.PaymentMethod;
import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.math.BigDecimal;

/**
 * Taxa e prazo de uma forma de pagamento.
 *
 * @param days dias da venda até cair a primeira parcela
 */
@Embeddable
record CardRate(
        @Enumerated(EnumType.STRING) @Column(nullable = false, columnDefinition = "varchar") PaymentMethod method,
        @Column(nullable = false) int installments,
        @Column(nullable = false) BigDecimal percent,
        @Column(nullable = false) int days) {}
