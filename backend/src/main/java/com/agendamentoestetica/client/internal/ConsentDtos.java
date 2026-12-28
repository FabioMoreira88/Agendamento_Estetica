package com.agendamentoestetica.client.internal;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

final class ConsentDtos {

    private ConsentDtos() {}

    record PublishTermRequest(@NotNull ConsentType type, @NotBlank @Size(max = 20000) String body) {}

    @Schema(name = "ConsentTerm")
    record TermResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) ConsentType type,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int version,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String body,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant publishedAt) {}

    @Schema(name = "GrantConsentRequest")
    record GrantRequest(@NotNull @Schema(description = "Termo mostrado ao cliente") UUID termId) {}

    @Schema(name = "Consent")
    record ConsentResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) ConsentType type,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int termVersion,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant grantedAt,
            @Schema(description = "Ausente enquanto o consentimento vale") Instant revokedAt) {}
}
