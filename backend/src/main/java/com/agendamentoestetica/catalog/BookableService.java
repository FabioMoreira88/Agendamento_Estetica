package com.agendamentoestetica.catalog;

import java.math.BigDecimal;
import java.util.Set;
import java.util.UUID;

/** O que a agenda precisa saber de um serviço. */
public record BookableService(
        UUID id,
        String name,
        int durationMinutes,
        int bufferMinutes,
        BigDecimal price,
        Set<UUID> resourceTypeIds,
        boolean active) {}
