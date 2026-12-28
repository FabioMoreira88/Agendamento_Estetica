package com.agendamentoestetica.identity.controller;

import com.agendamentoestetica.identity.config.AuthProperties;
import com.agendamentoestetica.identity.dto.AuthDtos;
import com.agendamentoestetica.identity.enums.ClientType;
import com.agendamentoestetica.identity.service.ClientAccountService;
import com.agendamentoestetica.identity.service.LoginService;
import com.agendamentoestetica.identity.service.PasswordService;
import com.agendamentoestetica.identity.service.SessionService;
import com.agendamentoestetica.shared.enums.ErrorCode;
import com.agendamentoestetica.shared.exception.ApiException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.time.Duration;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(AuthController.PATH)
@SecurityRequirements
@Tag(name = "Autenticação")
public class AuthController {

    public static final String PATH = "/api/v1/auth";
    public static final String COOKIE = "refresh_token";

    private final LoginService login;
    private final SessionService sessions;
    private final PasswordService passwords;
    private final ClientAccountService accounts;
    private final AuthProperties properties;

    public AuthController(
            LoginService login,
            SessionService sessions,
            PasswordService passwords,
            ClientAccountService accounts,
            AuthProperties properties) {
        this.login = login;
        this.sessions = sessions;
        this.passwords = passwords;
        this.accounts = accounts;
        this.properties = properties;
    }

    @PostMapping("/login")
    @Operation(operationId = "login", summary = "Entrar")
    public ResponseEntity<AuthDtos.TokenResponse> login(
            @Valid @RequestBody AuthDtos.LoginRequest body,
            HttpServletRequest request,
            @Parameter(hidden = true) @RequestHeader(name = HttpHeaders.USER_AGENT, required = false)
                    String userAgent) {
        return respond(login.login(
                body.email().strip(), body.password(), body.client(), request.getRemoteAddr(), userAgent));
    }

    @PostMapping("/refresh")
    @Operation(operationId = "refreshSession", summary = "Renovar a sessão")
    public ResponseEntity<AuthDtos.TokenResponse> refresh(
            @Valid @RequestBody(required = false) AuthDtos.RefreshRequest body,
            @Parameter(hidden = true) @CookieValue(name = COOKIE, required = false) String cookie) {
        return sessions.refresh(presented(body, cookie))
                .map(this::respond)
                .orElseThrow(() -> new ApiException(
                        ErrorCode.UNAUTHENTICATED, "Sua sessão terminou. Entre novamente para continuar."));
    }

    @PostMapping("/logout")
    @Operation(operationId = "logout", summary = "Sair")
    public ResponseEntity<Void> logout(
            @Valid @RequestBody(required = false) AuthDtos.RefreshRequest body,
            @Parameter(hidden = true) @CookieValue(name = COOKIE, required = false) String cookie) {
        sessions.end(presented(body, cookie));
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO))
                .build();
    }

    @PostMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(operationId = "setPassword", summary = "Definir a senha com o link de uso único")
    public void setPassword(@Valid @RequestBody AuthDtos.SetPasswordRequest body) {
        passwords.setWithLink(body.token(), body.password());
    }

    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(
            operationId = "requestSignup",
            summary = "Pedir o código para criar uma conta de cliente",
            description = "A resposta é a mesma quando o e-mail já tem conta. Quem lê o e-mail recebe a explicação")
    public void requestSignup(@Valid @RequestBody AuthDtos.EmailCodeRequest body, HttpServletRequest request) {
        accounts.requestSignup(body.email().strip(), request.getRemoteAddr());
    }

    @PostMapping("/signup-confirmation")
    @Operation(operationId = "confirmSignup", summary = "Criar a conta de cliente com o código e entrar")
    public ResponseEntity<AuthDtos.TokenResponse> confirmSignup(
            @Valid @RequestBody AuthDtos.ConfirmSignupRequest body,
            HttpServletRequest request,
            @Parameter(hidden = true) @RequestHeader(name = HttpHeaders.USER_AGENT, required = false)
                    String userAgent) {
        UUID userId = accounts.signUp(body, request.getRemoteAddr());
        return respond(sessions.start(userId, body.client(), userAgent));
    }

    @PostMapping("/password-reset")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(
            operationId = "requestPasswordReset",
            summary = "Pedir o código para recuperar a senha de um cliente",
            description = "A resposta é a mesma quando o e-mail não tem conta")
    public void requestPasswordReset(@Valid @RequestBody AuthDtos.EmailCodeRequest body, HttpServletRequest request) {
        accounts.requestPasswordReset(body.email().strip(), request.getRemoteAddr());
    }

    @PostMapping("/password-reset-confirmation")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(operationId = "confirmPasswordReset", summary = "Definir outra senha com o código")
    public void confirmPasswordReset(
            @Valid @RequestBody AuthDtos.ConfirmPasswordResetRequest body, HttpServletRequest request) {
        accounts.resetPassword(body, request.getRemoteAddr());
    }

    private static String presented(AuthDtos.RefreshRequest body, String cookie) {
        return body != null && body.refreshToken() != null ? body.refreshToken() : cookie;
    }

    private ResponseEntity<AuthDtos.TokenResponse> respond(SessionService.Tokens tokens) {
        boolean web = tokens.client() == ClientType.WEB;
        ResponseEntity.BodyBuilder response = ResponseEntity.ok();
        if (web && tokens.refreshToken() != null) {
            response.header(HttpHeaders.SET_COOKIE, cookie(tokens.refreshToken(), properties.sessionTtl()));
        }
        return response.body(new AuthDtos.TokenResponse(
                tokens.accessToken(),
                properties.accessTokenTtl().toSeconds(),
                web ? null : tokens.refreshToken()));
    }

    /** SameSite=Strict impede que outro site use o cookie; HttpOnly impede que o JavaScript o leia. */
    private String cookie(String value, Duration maxAge) {
        return ResponseCookie.from(COOKIE, value)
                .httpOnly(true)
                .secure(properties.secureCookies())
                .sameSite("Strict")
                .path(PATH)
                .maxAge(maxAge)
                .build()
                .toString();
    }
}
