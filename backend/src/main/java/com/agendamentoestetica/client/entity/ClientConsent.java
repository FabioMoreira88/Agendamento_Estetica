package com.agendamentoestetica.client.entity;

import com.agendamentoestetica.client.enums.ConsentType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;

/** Aceite de um termo. A retirada não apaga o registro, que prova o período em que valeu. */
@Entity
public class ClientConsent {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    private UUID clientId;

    /** Repetido do termo para o banco garantir um só consentimento vigente por tipo. */
    @Enumerated(EnumType.STRING)
    private ConsentType type;

    @ManyToOne(optional = false)
    @JoinColumn(name = "term_id")
    private ConsentTerm term;

    private Instant grantedAt;

    private UUID grantedBy;

    private Instant revokedAt;

    private UUID revokedBy;

    protected ClientConsent() {}

    public ClientConsent(UUID clientId, ConsentTerm term, UUID grantedBy) {
        this.clientId = clientId;
        this.type = term.getType();
        this.term = term;
        this.grantedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
        this.grantedBy = grantedBy;
    }

    public void revoke(UUID userId) {
        revokedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
        revokedBy = userId;
    }

    public UUID getId() {
        return id;
    }

    public UUID getClientId() {
        return clientId;
    }

    public ConsentTerm getTerm() {
        return term;
    }

    public Instant getGrantedAt() {
        return grantedAt;
    }

    public Instant getRevokedAt() {
        return revokedAt;
    }
}
