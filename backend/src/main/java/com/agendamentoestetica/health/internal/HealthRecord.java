package com.agendamentoestetica.health.internal;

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

/** Uma versão da ficha. Campo vazio significa que ninguém perguntou, não que a resposta é "nenhuma". */
@Entity
@Immutable
class HealthRecord {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    private UUID clientId;

    private int version;

    private String allergies;

    private String medications;

    private String conditions;

    private String procedures;

    @Enumerated(EnumType.STRING)
    private Pregnancy pregnancy;

    private String careNotes;

    private Instant recordedAt;

    private UUID recordedBy;

    protected HealthRecord() {}

    HealthRecord(UUID clientId, int version, HealthRecordDtos.SaveRequest answers, UUID recordedBy) {
        this.clientId = clientId;
        this.version = version;
        allergies = optional(answers.allergies());
        medications = optional(answers.medications());
        conditions = optional(answers.conditions());
        procedures = optional(answers.procedures());
        pregnancy = answers.pregnancy();
        careNotes = optional(answers.careNotes());
        recordedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
        this.recordedBy = recordedBy;
    }

    private static String optional(String text) {
        return text == null || text.isBlank() ? null : text.strip();
    }

    int getVersion() {
        return version;
    }

    String getAllergies() {
        return allergies;
    }

    String getMedications() {
        return medications;
    }

    String getConditions() {
        return conditions;
    }

    String getProcedures() {
        return procedures;
    }

    Pregnancy getPregnancy() {
        return pregnancy;
    }

    String getCareNotes() {
        return careNotes;
    }

    Instant getRecordedAt() {
        return recordedAt;
    }

    UUID getRecordedBy() {
        return recordedBy;
    }
}
