package com.agendamentoestetica.catalog.internal;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

/** Campos editáveis de um serviço, já normalizados. */
record ServiceDetails(
        UUID categoryId,
        String name,
        String description,
        int durationMinutes,
        int bufferMinutes,
        BigDecimal price,
        ServiceCosts costs,
        Set<UUID> resourceTypeIds) {}
