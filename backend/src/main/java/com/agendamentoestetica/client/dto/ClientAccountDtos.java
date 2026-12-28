package com.agendamentoestetica.client.dto;

import static io.swagger.v3.oas.annotations.media.Schema.RequiredMode.REQUIRED;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class ClientAccountDtos {

    private ClientAccountDtos() {}

    @Schema(
            name = "ClientAccountMatch",
            description = "Uma conta do aplicativo e um cadastro que parece ser da mesma pessoa")
    public record MatchResponse(
            @Schema(requiredMode = REQUIRED) UUID accountId,
            @Schema(requiredMode = REQUIRED, description = "Cadastro criado com a conta") ClientDtos.Summary account,
            @Schema(requiredMode = REQUIRED, description = "Cadastro que já existia") ClientDtos.Summary client,
            @Schema(requiredMode = REQUIRED) boolean sameEmail,
            @Schema(requiredMode = REQUIRED) boolean samePhone) {}

    @Schema(name = "ClientAccountStatus")
    public record StatusResponse(
            @Schema(description = "Ausente quando o cliente não usa o aplicativo") UUID accountId,
            @Schema(requiredMode = REQUIRED) List<RecordResponse> records) {}

    @Schema(name = "ClientAccountRecord", description = "Cadastro que a conta alcança")
    public record RecordResponse(
            @Schema(requiredMode = REQUIRED) UUID clientId,
            @Schema(requiredMode = REQUIRED) String clientName,
            @Schema(requiredMode = REQUIRED, description = "Recebe os próximos agendamentos") boolean main,
            @Schema(requiredMode = REQUIRED, description = "Se a equipe pode desligar da conta") boolean removable,
            @Schema(requiredMode = REQUIRED) Instant linkedAt) {}

    @Schema(name = "ReviewClientAccountRequest")
    public record ReviewRequest(@NotNull UUID clientId) {}
}
