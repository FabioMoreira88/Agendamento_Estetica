package com.agendamentoestetica.client.internal;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.UuidGenerator;

/** Texto que o cliente aceita. Nunca muda: um texto novo é outra versão. */
@Entity
@Immutable
class ConsentTerm {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Enumerated(EnumType.STRING)
    private ConsentType type;

    private int version;

    private String body;

    private Instant publishedAt;

    private UUID publishedBy;

    protected ConsentTerm() {}

    ConsentTerm(ConsentType type, int version, String body, UUID publishedBy) {
        this.type = type;
        this.version = version;
        this.body = body;
        this.publishedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
        this.publishedBy = publishedBy;
    }

    UUID getId() {
        return id;
    }

    ConsentType getType() {
        return type;
    }

    int getVersion() {
        return version;
    }

    String getBody() {
        return body;
    }

    Instant getPublishedAt() {
        return publishedAt;
    }
}
