package com.agendamentoestetica.health.dto;

import com.agendamentoestetica.health.enums.Pregnancy;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class HealthRecordDtos {

    private HealthRecordDtos() {}

    @Schema(name = "SaveHealthRecordRequest", description = "Substitui a ficha inteira por uma nova versão")
    public record SaveRequest(
            @NotNull @Min(0) @Schema(description = "Versão lida antes da edição, ou 0 na primeira ficha")
                    Integer version,
            @Size(max = 2000) String allergies,
            @Size(max = 2000) @Schema(description = "Inclui ácidos e tratamentos de pele") String medications,
            @Size(max = 2000) @Schema(description = "Doenças e condições de saúde") String conditions,
            @Size(max = 2000) @Schema(description = "Cirurgias e procedimentos estéticos recentes") String procedures,
            Pregnancy pregnancy,
            @Size(max = 2000) @Schema(description = "Outros cuidados no atendimento") String careNotes) {

        /** Dados de saúde nunca vão para o log. */
        @Override
        public String toString() {
            return "SaveHealthRecordRequest";
        }
    }

    @Schema(name = "HealthRecordVersion")
    public record VersionResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int version,
            String allergies,
            String medications,
            String conditions,
            String procedures,
            Pregnancy pregnancy,
            String careNotes,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant recordedAt,
            String recordedBy) {

        @Override
        public String toString() {
            return "HealthRecordVersion";
        }
    }

    @Schema(name = "HealthRecordClient")
    public record ClientResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name) {}

    @Schema(name = "HealthRecord")
    public record Response(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) ClientResponse client,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "Se o consentimento do cliente vale hoje. Sem ele, as versões não são mostradas")
                    boolean consented,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Da mais nova para a mais antiga")
                    List<VersionResponse> versions,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Se há ficha guardada que você pode apagar")
                    boolean erasable) {}
}
