package com.agendamentoestetica.professional.internal;

import java.util.Set;
import java.util.UUID;

/** Campos editáveis de um profissional, já normalizados. */
record ProfessionalDetails(
        String name,
        String phone,
        String email,
        String specialties,
        UUID userId,
        Set<UUID> unitIds,
        Set<UUID> serviceIds) {}
