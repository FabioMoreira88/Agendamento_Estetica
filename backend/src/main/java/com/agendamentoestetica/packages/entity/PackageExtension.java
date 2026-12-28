package com.agendamentoestetica.packages.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.UuidGenerator;

/** Prorrogação da validade. O banco recusa alterações. */
@Entity
@Immutable
public class PackageExtension {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(nullable = false)
    private LocalDate fromDay;

    @Column(nullable = false)
    private LocalDate toDay;

    @Column(nullable = false)
    private String reason;

    @Column(nullable = false)
    private Instant extendedAt;

    @Column(nullable = false)
    private UUID extendedBy;

    protected PackageExtension() {}

    PackageExtension(LocalDate fromDay, LocalDate toDay, String reason, UUID extendedBy) {
        this.fromDay = fromDay;
        this.toDay = toDay;
        this.reason = reason;
        this.extendedBy = extendedBy;
        extendedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    public UUID getId() {
        return id;
    }

    public LocalDate getFromDay() {
        return fromDay;
    }

    public LocalDate getToDay() {
        return toDay;
    }

    public String getReason() {
        return reason;
    }

    public Instant getExtendedAt() {
        return extendedAt;
    }

    public UUID getExtendedBy() {
        return extendedBy;
    }
}
