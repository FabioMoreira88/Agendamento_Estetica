package com.agendamentoestetica.packages;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

/** Totais dos pacotes para os demais módulos. Não confere permissões. */
public interface PackageLedger {

    /** Pacotes com sessões a usar que vencem de um dia até outro, vendidos na unidade. */
    List<ExpiringPackage> findExpiring(UUID unitId, LocalDate from, LocalDate to);

    /** @param remaining sessões que ainda podem ser usadas */
    record ExpiringPackage(UUID id, UUID clientId, LocalDate expiresOn, int remaining) {}

    /** Valor das sessões usadas de um dia até outro, na unidade de cada atendimento. */
    BigDecimal sumUsed(Collection<UUID> unitIds, LocalDate from, LocalDate to);
}
