package com.agendamentoestetica.identity.service;

import com.agendamentoestetica.identity.entity.AppUser;
import com.agendamentoestetica.identity.enums.ClientType;
import com.agendamentoestetica.identity.repository.AppUserRepository;
import com.agendamentoestetica.shared.enums.ErrorCode;
import com.agendamentoestetica.shared.exception.ApiException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class LoginService {

    private final AppUserRepository users;
    private final PasswordEncoder encoder;
    private final AttemptLimiter attempts;
    private final SessionService sessions;
    private final String decoyHash;

    public LoginService(
            AppUserRepository users, PasswordEncoder encoder, AttemptLimiter attempts, SessionService sessions) {
        this.users = users;
        this.encoder = encoder;
        this.attempts = attempts;
        this.sessions = sessions;
        this.decoyHash = encoder.encode(SecretTokens.generate());
    }

    /**
     * A resposta é a mesma para e-mail inexistente, senha errada e usuário desativado, e leva o mesmo tempo. Assim
     * ninguém descobre quem tem cadastro. Fora de transação, para não segurar uma conexão durante o Argon2.
     */
    public SessionService.Tokens login(String email, String password, ClientType client, String address, String userAgent) {
        attempts.countLogin(email, address);
        AppUser user = users.findByEmail(email).orElse(null);
        String hash = user == null || user.getPasswordHash() == null ? decoyHash : user.getPasswordHash();
        boolean matches = encoder.matches(password, hash);
        if (!matches || user == null || !user.isActive()) {
            throw new ApiException(ErrorCode.INVALID_CREDENTIALS, "E-mail ou senha incorretos.");
        }
        attempts.loginSucceeded(email, address);
        return sessions.start(user.getId(), client, userAgent);
    }
}
