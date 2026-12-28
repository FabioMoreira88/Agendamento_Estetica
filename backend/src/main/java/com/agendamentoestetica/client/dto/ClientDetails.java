package com.agendamentoestetica.client.dto;

import com.agendamentoestetica.shared.entity.Address;
import java.time.LocalDate;

/** Campos editáveis de um cliente, já normalizados. */
public record ClientDetails(
        String name,
        String cpf,
        String phone,
        String whatsapp,
        String email,
        LocalDate birthDate,
        Address address,
        String preferences,
        String notes,
        boolean whatsappNotices) {}
