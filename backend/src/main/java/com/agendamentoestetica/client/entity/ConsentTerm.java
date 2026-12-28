package com.agendamentoestetica.client.entity;

import com.agendamentoestetica.client.enums.ConsentType;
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
public class ConsentTerm {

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

    public ConsentTerm(ConsentType type, int version, String body, UUID publishedBy) {
        this.type = type;
        this.version = version;
        this.body = body;
        this.publishedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
        this.publishedBy = publishedBy;
    }

    public UUID getId() {
        return id;
    }

    public ConsentType getType() {
        return type;
    }

    public int getVersion() {
        return version;
    }

    public String getBody() {
        return body;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }
}
