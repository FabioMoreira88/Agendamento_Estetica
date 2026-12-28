package com.agendamentoestetica.identity.dto;

import com.agendamentoestetica.identity.enums.RoleCode;
import com.agendamentoestetica.shared.PhoneFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public final class UserDtos {

    private UserDtos() {}

    public record RoleInUnit(
            @NotNull RoleCode role,
            @Schema(description = "Ausente quando o perfil vale em todas as unidades") UUID unitId) {}

    public record CreateUserRequest(
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Email @Size(max = 254) String email,
            @Pattern(regexp = PhoneFormat.PERSON_REGEX, message = PhoneFormat.PERSON_MESSAGE)
                    @Size(max = 20)
                    String phone,
            @NotEmpty Set<@Valid @NotNull RoleInUnit> roles) {}

    @Schema(description = "Campos ausentes ficam como estão")
    public record UpdateUserRequest(
            @NotNull @Schema(description = "Versão lida antes da edição") Long version,
            @Size(min = 1, max = 120) @Pattern(regexp = ".*\\S.*", message = "não deve estar em branco") String name,
            @Size(min = 1, max = 254) @Email String email,
            @Schema(description = "Texto vazio remove o telefone")
                    @Pattern(regexp = PhoneFormat.PERSON_REGEX_OR_EMPTY, message = PhoneFormat.PERSON_MESSAGE)
                    @Size(max = 20)
                    String phone,
            @Schema(description = "Desativar encerra as sessões e invalida os links") Boolean active) {}

    public record UpdateRolesRequest(
            @NotNull @Schema(description = "Versão lida antes da edição") Long version,
            @NotEmpty @Schema(description = "Lista completa; o que faltar é retirado")
                    Set<@Valid @NotNull RoleInUnit> roles) {}

    public record UserRole(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) RoleCode role,
            UUID unitId,
            String unitName) {}

    @Schema(name = "User")
    public record UserResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String name,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String email,
            String phone,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) boolean active,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Falso até definir a senha pelo convite")
                    boolean passwordSet,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Se você pode editar este usuário")
                    boolean editable,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<UserRole> roles,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) long version,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant createdAt,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant updatedAt) {}

    public record AccessLinkResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Só aparece nesta resposta")
                    String token,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) Instant expiresAt) {

        @Override
        public String toString() {
            return "AccessLinkResponse";
        }
    }
}
