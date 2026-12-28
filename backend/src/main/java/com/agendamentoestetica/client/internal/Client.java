package com.agendamentoestetica.client.internal;

import com.agendamentoestetica.shared.Address;
import com.agendamentoestetica.shared.BaseEntity;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import java.time.LocalDate;

@Entity
class Client extends BaseEntity {

    @Column(nullable = false)
    private String name;

    private String cpf;

    private String phone;

    private String phoneDigits;

    private String whatsapp;

    private String whatsappDigits;

    private String email;

    private LocalDate birthDate;

    @Embedded
    @AttributeOverride(name = "postalCode", column = @Column(name = "address_postal_code"))
    @AttributeOverride(name = "street", column = @Column(name = "address_street"))
    @AttributeOverride(name = "number", column = @Column(name = "address_number"))
    @AttributeOverride(name = "complement", column = @Column(name = "address_complement"))
    @AttributeOverride(name = "district", column = @Column(name = "address_district"))
    @AttributeOverride(name = "city", column = @Column(name = "address_city"))
    @AttributeOverride(name = "state", column = @Column(name = "address_state"))
    private Address address;

    private String preferences;

    private String notes;

    @Column(nullable = false)
    private boolean active = true;

    protected Client() {}

    Client(ClientDetails details) {
        update(details);
    }

    final void update(ClientDetails details) {
        name = details.name();
        cpf = details.cpf();
        phone = details.phone();
        phoneDigits = Digits.ofPhone(phone);
        whatsapp = details.whatsapp();
        whatsappDigits = Digits.ofPhone(whatsapp);
        email = details.email();
        birthDate = details.birthDate();
        address = details.address();
        preferences = details.preferences();
        notes = details.notes();
    }

    ClientDetails getDetails() {
        return new ClientDetails(name, cpf, phone, whatsapp, email, birthDate, address, preferences, notes);
    }

    void setActive(boolean active) {
        this.active = active;
    }

    String getName() {
        return name;
    }

    boolean isActive() {
        return active;
    }
}
