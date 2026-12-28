package com.agendamentoestetica.client.entity;

import com.agendamentoestetica.client.dto.ClientDetails;
import com.agendamentoestetica.client.validation.Digits;
import com.agendamentoestetica.shared.entity.Address;
import com.agendamentoestetica.shared.entity.BaseEntity;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

@Entity
public class Client extends BaseEntity {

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
    private boolean whatsappNotices;

    @Column(nullable = false)
    private boolean active = true;

    private Instant deletionRequestedAt;

    protected Client() {}

    public Client(ClientDetails details) {
        update(details);
    }

    public final void update(ClientDetails details) {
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
        whatsappNotices = details.whatsappNotices();
    }

    public ClientDetails getDetails() {
        return new ClientDetails(
                name, cpf, phone, whatsapp, email, birthDate, address, preferences, notes, whatsappNotices);
    }

    /** A pessoa abriu uma conta no aplicativo: valem os dados que ela informou, e um pedido de exclusão antigo cai. */
    public void adoptedBy(String name, String phone, String email) {
        update(getDetails().withContact(name, phone, email));
        active = true;
        deletionRequestedAt = null;
    }

    /** Marca o cadastro para a gerência decidir o que precisa ser guardado. */
    public void requestDeletion() {
        deletionRequestedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    /** Apaga todos os dados pessoais. Só para cadastros sem nenhum registro. */
    public void erase() {
        update(new ClientDetails("Cadastro excluído", null, null, null, null, null, null, null, null, false));
        active = false;
    }

    /** A própria pessoa escolheu receber ou não os avisos. */
    public void setWhatsappNotices(boolean accepted) {
        whatsappNotices = accepted;
    }

    public Instant getDeletionRequestedAt() {
        return deletionRequestedAt;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public String getName() {
        return name;
    }

    public boolean isActive() {
        return active;
    }
}
