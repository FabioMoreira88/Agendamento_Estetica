package com.agendamentoestetica.identity.dto;

import com.agendamentoestetica.identity.enums.ClientType;
import com.agendamentoestetica.identity.validation.Password;
import com.agendamentoestetica.shared.PhoneFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Os textos com senha ou token não têm {@code toString} útil de propósito, para não irem parar em logs. */
public final class AuthDtos {

    private static final String CODE = "\\d{6}";
    private static final String CODE_MESSAGE = "deve ter seis números";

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

    @Schema(name = "RequestEmailCodeRequest")
    public record EmailCodeRequest(@NotBlank @Email @Size(max = 254) String email) {

        @Override
        public String toString() {
            return "EmailCodeRequest";
        }
    }

    public record ConfirmSignupRequest(
            @NotBlank @Email @Size(max = 254) String email,
            @NotNull @Pattern(regexp = CODE, message = CODE_MESSAGE) String code,
            @NotBlank @Size(max = 120) String name,
            @NotNull @Pattern(regexp = PhoneFormat.PERSON_REGEX, message = PhoneFormat.PERSON_MESSAGE)
                    @Size(max = 20)
                    String phone,
            @Password String password,
            @NotNull ClientType client) {

        @Override
        public String toString() {
            return "ConfirmSignupRequest";
        }
    }

    public record ConfirmPasswordResetRequest(
            @NotBlank @Email @Size(max = 254) String email,
            @NotNull @Pattern(regexp = CODE, message = CODE_MESSAGE) String code,
            @Password String password) {

        @Override
        public String toString() {
            return "ConfirmPasswordResetRequest";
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
