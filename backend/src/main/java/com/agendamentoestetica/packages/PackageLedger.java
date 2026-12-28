package com.agendamentoestetica.packages;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.UUID;

/** Totais dos pacotes para os demais módulos. Não confere permissões. */
public interface PackageLedger {

    /** Valor das sessões usadas de um dia até outro, na unidade de cada atendimento. */
    BigDecimal sumUsed(Collection<UUID> unitIds, LocalDate from, LocalDate to);
}
