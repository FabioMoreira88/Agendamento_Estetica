package com.agendamentoestetica.client.internal;

import com.agendamentoestetica.shared.Address;
import java.time.LocalDate;

/** Campos editáveis de um cliente, já normalizados. */
record ClientDetails(
        String name,
        String cpf,
        String phone,
        String whatsapp,
        String email,
        LocalDate birthDate,
        Address address,
        String preferences,
        String notes) {}
