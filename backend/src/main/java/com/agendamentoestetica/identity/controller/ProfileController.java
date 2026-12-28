package com.agendamentoestetica.identity.controller;

import com.agendamentoestetica.identity.dto.ProfileDtos;
import com.agendamentoestetica.identity.service.AccessTokens;
import com.agendamentoestetica.identity.service.ClientAccountService;
import com.agendamentoestetica.identity.service.PasswordService;
import com.agendamentoestetica.identity.service.ProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/me")
@Tag(name = "Meu perfil")
public class ProfileController {

    private final ProfileService profiles;
    private final PasswordService passwords;
    private final ClientAccountService accounts;

    public ProfileController(
            ProfileService profiles, PasswordService passwords, ClientAccountService accounts) {
        this.profiles = profiles;
        this.passwords = passwords;
        this.accounts = accounts;
    }

    @GetMapping
    @Operation(operationId = "getProfile", summary = "Ver o próprio perfil e suas permissões")
    public ProfileDtos.Profile get(@Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt) {
        return profiles.get(userId(jwt));
    }

    @PatchMapping
    @Operation(operationId = "updateProfile", summary = "Editar o próprio perfil")
    public ProfileDtos.Profile update(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ProfileDtos.UpdateProfileRequest request) {
        return profiles.update(userId(jwt), request);
    }

    @PutMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(operationId = "changePassword", summary = "Trocar a senha e encerrar as outras sessões")
    public void changePassword(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ProfileDtos.ChangePasswordRequest request) {
        UUID sessionId = UUID.fromString(jwt.getClaimAsString(AccessTokens.SESSION_CLAIM));
        passwords.change(userId(jwt), sessionId, request.currentPassword(), request.newPassword());
    }

    @PostMapping("/closure")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(
            operationId = "closeAccount",
            summary = "Excluir a própria conta de cliente",
            description = "Não pode ser desfeito. Recusado enquanto houver horário marcado")
    public void close(
            @Parameter(hidden = true) @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody ProfileDtos.CloseAccountRequest request) {
        accounts.close(userId(jwt), request.password());
    }

    private static UUID userId(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
