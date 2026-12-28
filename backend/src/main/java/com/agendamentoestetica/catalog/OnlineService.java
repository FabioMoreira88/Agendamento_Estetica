package com.agendamentoestetica.catalog;

import java.math.BigDecimal;
import java.util.UUID;

/** O que o cliente vê de um serviço no aplicativo. */
public record OnlineService(
        UUID id, String name, String description, String category, int durationMinutes, BigDecimal price) {}
