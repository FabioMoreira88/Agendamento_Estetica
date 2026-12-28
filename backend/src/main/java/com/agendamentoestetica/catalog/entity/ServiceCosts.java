package com.agendamentoestetica.catalog.entity;

import com.agendamentoestetica.catalog.enums.CommissionType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import java.math.BigDecimal;
import java.math.RoundingMode;

/** Valores internos do estabelecimento, que só quem edita o catálogo vê. */
@Embeddable
@Schema(description = "Comissão sem tipo e sem valor significa que o serviço não gera comissão")
public record ServiceCosts(
        @DecimalMin("0") @Digits(integer = 10, fraction = 2) BigDecimal estimatedCost,
        @Enumerated(EnumType.STRING) CommissionType commissionType,
        @DecimalMin("0.01") @Digits(integer = 10, fraction = 2) BigDecimal commissionValue) {

    private static final BigDecimal MAX_PERCENT = BigDecimal.valueOf(100);

    public boolean hasValidCommission() {
        if (commissionType == null || commissionValue == null) {
            return commissionType == null && commissionValue == null;
        }
        return commissionType != CommissionType.PERCENT || commissionValue.compareTo(MAX_PERCENT) <= 0;
    }

    /** Mesma escala do banco, para que a auditoria não veja diferença entre 10 e 10,00. */
    public ServiceCosts normalized() {
        return new ServiceCosts(money(estimatedCost), commissionType, money(commissionValue));
    }

    public static BigDecimal money(BigDecimal value) {
        return value == null ? null : value.setScale(2, RoundingMode.UNNECESSARY);
    }
}
