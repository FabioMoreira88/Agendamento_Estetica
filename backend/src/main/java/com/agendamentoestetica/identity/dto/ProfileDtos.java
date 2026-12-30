package com.agendamentoestetica.identity.dto;

import com.agendamentoestetica.identity.validation.Password;
import com.agendamentoestetica.organization.UnitSummary;
import com.agendamentoestetica.shared.PhoneFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

public final class ProfileDtos {

    private ProfileDtos() {}

    public record Profile(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String email,
            String phone,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long version,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<AccessGrant> access,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Unidades ativas em que pode atuar")
                    List<UnitSummary> units,
            @Schema(
                    requiredMode = Schema.RequiredMode.REQUIRED,
                    description = "Se o estabelecimento trabalha com comissão. Sem ela, as telas escondem o assunto")
                    boolean commissionsEnabled) {}

    @Schema(description = "Campos ausentes ficam como estão")
    public record UpdateProfileRequest(
            @NotNull @Schema(description = "Versão lida antes da edição") Long version,
            @Size(min = 1, max = 120) @Pattern(regexp = ".*\\S.*", message = "não deve estar em branco") String name,
            @Schema(description = "Texto vazio remove o telefone")
                    @Pattern(regexp = PhoneFormat.PERSON_REGEX_OR_EMPTY, message = PhoneFormat.PERSON_MESSAGE)
                    @Size(max = 20)
                    String phone) {}

    public record ChangePasswordRequest(
            @NotBlank @Size(max = 128) String currentPassword, @Password String newPassword) {

        @Override
        public String toString() {
            return "ChangePasswordRequest";
        }
    }

    public record CloseAccountRequest(@NotBlank @Size(max = 128) String password) {

        @Override
        public String toString() {
            return "CloseAccountRequest";
        }
    }
}
