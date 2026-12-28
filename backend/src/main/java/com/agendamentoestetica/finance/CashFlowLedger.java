package com.agendamentoestetica.finance;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Fluxo de caixa para os demais módulos. Confere a permissão de ver o fluxo de caixa. */
public interface CashFlowLedger {

    /**
     * @param expectedIn o que ainda deve entrar, e {@code expectedOut} o que ainda deve sair
     * @param balance saldo no fim do dia. Sem o saldo inicial de todas as unidades, é o resultado desde o começo
     */
    record Day(
            LocalDate day,
            BigDecimal received,
            BigDecimal paid,
            BigDecimal expectedIn,
            BigDecimal expectedOut,
            BigDecimal balance) {}

    /** @param unitId nulo para todas as unidades ao alcance de quem consulta */
    List<Day> findDays(UUID unitId, LocalDate from, LocalDate to);
}
