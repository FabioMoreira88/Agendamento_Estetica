package com.agendamentoestetica.identity.internal;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Os textos com senha ou token não têm {@code toString} útil de propósito, para não irem parar em logs. */
final class AuthDtos {

    private AuthDtos() {}

    record LoginRequest(
            @NotBlank @Size(max = 254) String email,
            @NotBlank @Size(max = 128) String password,
            @NotNull ClientType client) {

        @Override
        public String toString() {
            return "LoginRequest";
        }
    }

    record RefreshRequest(
            @Schema(description = "Só no aplicativo; a web usa o cookie") @Size(max = 200) String refreshToken) {

        @Override
        public String toString() {
            return "RefreshRequest";
        }
    }

    record TokenResponse(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) String accessToken,
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "Validade em segundos") long expiresIn,
            @Schema(description = "Só no aplicativo. Se ausente na renovação, continue com o token que já tem")
                    String refreshToken) {

        @Override
        public String toString() {
            return "TokenResponse";
        }
    }

    record SetPasswordRequest(
            @NotBlank @Size(max = 200) @Schema(description = "Segredo recebido no link") String token,
            @Password String password) {

        @Override
        public String toString() {
            return "SetPasswordRequest";
        }
    }
}
