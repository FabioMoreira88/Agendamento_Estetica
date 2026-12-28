package com.agendamentoestetica.professional;

import java.util.Set;
import java.util.UUID;

/** O que a agenda de uma unidade precisa saber de um profissional. */
public record BookableProfessional(UUID id, String name, Set<UUID> serviceIds, WorkWeek workWeek) {}
