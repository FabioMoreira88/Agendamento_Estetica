package com.agendamentoestetica.commission;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** Totais das comissões para os demais módulos. Não confere permissões. */
public interface CommissionLedger {

    /** Quanto uma unidade pagou de comissões em um dia. */
    record DayTotal(UUID unitId, LocalDate paidOn, BigDecimal amount) {}

    /** Pagamentos feitos de um dia até outro, sem os desfeitos. */
    List<DayTotal> findPaid(Collection<UUID> unitIds, LocalDate from, LocalDate to);

    /** Comissões dos serviços feitos no período, já pagas ou não. */
    BigDecimal sumEarned(Collection<UUID> unitIds, LocalDate from, LocalDate to);

    /** Quanto já pode ser pago e ainda não foi. */
    BigDecimal sumPayable(Collection<UUID> unitIds);
}
