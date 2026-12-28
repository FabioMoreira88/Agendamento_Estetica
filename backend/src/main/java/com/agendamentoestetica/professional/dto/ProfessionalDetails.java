package com.agendamentoestetica.professional.dto;

import java.util.Set;
import java.util.UUID;

/** Campos editáveis de um profissional, já normalizados. */
public record ProfessionalDetails(
        String name,
        String phone,
        String email,
        String specialties,
        UUID userId,
        Set<UUID> unitIds,
        Set<UUID> serviceIds) {}
