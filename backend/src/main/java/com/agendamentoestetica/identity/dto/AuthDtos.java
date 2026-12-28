package com.agendamentoestetica.identity.dto;

import com.agendamentoestetica.identity.enums.ClientType;
import com.agendamentoestetica.identity.validation.Password;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Os textos com senha ou token não têm {@code toString} útil de propósito, para não irem parar em logs. */
public final class AuthDtos {

    private AuthDtos() {}

    public record LoginRequest(
            @NotBlank @Size(max = 254) String email,
            @NotBlank @Size(max = 128) String password,
            @NotNull ClientType client) {

        @Override
        public String toString() {
            return "LoginRequest";
        }
    }

    public record RefreshRequest(
            @Schema(description = "Só no aplicativo; a web usa o cookie") @Size(max = 200) String refreshToken) {

        @Override
        public String toString() {
            return "RefreshRequest";
        }
    }

    public record TokenResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String accessToken,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Validade em segundos") long expiresIn,
            @Schema(description = "Só no aplicativo. Se ausente na renovação, continue com o token que já tem")
                    String refreshToken) {

        @Override
        public String toString() {
            return "TokenResponse";
        }
    }

    public record SetPasswordRequest(
            @NotBlank @Size(max = 200) @Schema(description = "Segredo recebido no link") String token,
            @Password String password) {

        @Override
        public String toString() {
            return "SetPasswordRequest";
        }
    }
}
