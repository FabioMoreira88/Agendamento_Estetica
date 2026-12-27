package com.agendamentoestetica.identity.internal;

import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.shared.ApiException;
import com.agendamentoestetica.shared.ErrorCode;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class PasswordService {

    private final AppUserRepository users;
    private final UserTokenRepository links;
    private final UserSessionRepository sessions;
    private final PasswordEncoder encoder;
    private final AttemptLimiter attempts;
    private final AuditTrail audit;
    private final AuthProperties properties;

    PasswordService(
            AppUserRepository users,
            UserTokenRepository links,
            UserSessionRepository sessions,
            PasswordEncoder encoder,
            AttemptLimiter attempts,
            AuditTrail audit,
            AuthProperties properties) {
        this.users = users;
        this.links = links;
        this.sessions = sessions;
        this.encoder = encoder;
        this.attempts = attempts;
        this.audit = audit;
        this.properties = properties;
    }

    record IssuedLink(String token, Instant expiresAt) {}

    /** Cria um link para definir a senha e invalida os anteriores. O segredo só existe nesta resposta. */
    @Transactional
    IssuedLink issueLink(UUID userId, UUID auditUnitId) {
        links.invalidateOpen(userId);
        String token = SecretTokens.generate();
        UserToken link = links.save(new UserToken(userId, SecretTokens.hash(token), properties.linkTtl()));
        audit.record(new AuditEntry("user.access_link_issued", "user", userId, auditUnitId, Map.of()));
        return new IssuedLink(token, link.getExpiresAt());
    }

    /** Define a senha com o link e encerra todas as sessões abertas. */
    @Transactional
    void setWithLink(String token, String newPassword) {
        String hash = SecretTokens.hash(token);
        if (links.consume(hash) == 0) {
            throw invalidLink();
        }
        AppUser user = links.findByTokenHash(hash)
                .flatMap(link -> users.findById(link.getUserId()))
                .filter(AppUser::isActive)
                .orElseThrow(PasswordService::invalidLink);
        replace(user, newPassword, null);
    }

    /** Troca a senha de quem está logado e encerra as outras sessões. */
    @Transactional
    void change(UUID userId, UUID sessionId, String currentPassword, String newPassword) {
        AppUser user = users.findById(userId).orElseThrow();
        attempts.countPasswordChange(userId);
        if (!encoder.matches(currentPassword, user.getPasswordHash())) {
            throw new ApiException(ErrorCode.WRONG_PASSWORD, "A senha atual está incorreta.");
        }
        replace(user, newPassword, sessionId);
    }

    private void replace(AppUser user, String newPassword, UUID keepSessionId) {
        user.setPasswordHash(encoder.encode(newPassword));
        sessions.revokeAll(user.getId(), keepSessionId);
        links.invalidateOpen(user.getId());
        audit.recordAs(
                user.getId(), new AuditEntry("auth.password_changed", "user", user.getId(), null, Map.of()));
        attempts.passwordChanged(user);
    }

    private static ApiException invalidLink() {
        return new ApiException(ErrorCode.INVALID_LINK, "Este link venceu ou já foi usado. Peça um novo.");
    }
}
