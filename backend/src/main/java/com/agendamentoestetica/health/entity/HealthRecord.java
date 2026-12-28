package com.agendamentoestetica.health.entity;

import com.agendamentoestetica.health.dto.HealthRecordDtos;
import com.agendamentoestetica.health.enums.Pregnancy;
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
public class HealthRecord {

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

    public HealthRecord(UUID clientId, int version, HealthRecordDtos.SaveRequest answers, UUID recordedBy) {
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

    public int getVersion() {
        return version;
    }

    public String getAllergies() {
        return allergies;
    }

    public String getMedications() {
        return medications;
    }

    public String getConditions() {
        return conditions;
    }

    public String getProcedures() {
        return procedures;
    }

    public Pregnancy getPregnancy() {
        return pregnancy;
    }

    public String getCareNotes() {
        return careNotes;
    }

    public Instant getRecordedAt() {
        return recordedAt;
    }

    public UUID getRecordedBy() {
        return recordedBy;
    }
}
