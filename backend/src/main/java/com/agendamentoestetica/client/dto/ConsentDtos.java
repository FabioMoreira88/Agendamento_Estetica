package com.agendamentoestetica.client.dto;

import com.agendamentoestetica.client.enums.ConsentType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public final class ConsentDtos {

    private ConsentDtos() {}

    public record PublishTermRequest(@NotNull ConsentType type, @NotBlank @Size(max = 20000) String body) {}

    @Schema(name = "ConsentTerm")
    public record TermResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) ConsentType type,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int version,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String body,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant publishedAt) {}

    @Schema(name = "GrantConsentRequest")
    public record GrantRequest(@NotNull @Schema(description = "Termo mostrado ao cliente") UUID termId) {}

    @Schema(name = "Consent")
    public record ConsentResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) ConsentType type,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) int termVersion,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant grantedAt,
            @Schema(description = "Ausente enquanto o consentimento vale") Instant revokedAt) {}

    @Schema(name = "OwnConsent", description = "Um termo atual e a resposta do próprio cliente")
    public record OwnConsentResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) TermResponse term,
            @Schema(description = "Ausente quando o cliente não aceitou") UUID consentId,
            Instant grantedAt,
            @Schema(
                            requiredMode = Schema.RequiredMode.REQUIRED,
                            description = "Se o aceite vale para uma versão anterior do texto")
                    boolean outdated) {}
}
