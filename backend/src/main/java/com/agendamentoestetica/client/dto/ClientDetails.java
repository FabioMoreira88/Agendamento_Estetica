package com.agendamentoestetica.client.dto;

import com.agendamentoestetica.shared.PhoneFormat;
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
        boolean whatsappNotices) {

    public ClientDetails {
        phone = PhoneFormat.normalize(phone);
        whatsapp = PhoneFormat.normalize(whatsapp);
    }

    public ClientDetails withContact(String name, String phone, String email) {
        return new ClientDetails(
                name, cpf, phone, whatsapp, email, birthDate, address, preferences, notes, whatsappNotices);
    }

    /** Os campos preenchidos de {@code other} no lugar destes. O que veio vazio não apaga nada. */
    public ClientDetails completedWith(ClientDetails other) {
        return new ClientDetails(
                other.name,
                preferred(other.cpf, cpf),
                preferred(other.phone, phone),
                preferred(other.whatsapp, whatsapp),
                preferred(other.email, email),
                preferred(other.birthDate, birthDate),
                other.address == null || other.address.isBlank() ? address : other.address,
                preferred(other.preferences, preferences),
                preferred(other.notes, notes),
                whatsappNotices || other.whatsappNotices);
    }

    private static <T> T preferred(T value, T otherwise) {
        return value == null ? otherwise : value;
    }
}
