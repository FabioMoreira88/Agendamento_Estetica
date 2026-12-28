package com.agendamentoestetica.identity.service;

import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.identity.config.AuthProperties;
import com.agendamentoestetica.identity.entity.AppUser;
import com.agendamentoestetica.identity.entity.UserToken;
import com.agendamentoestetica.identity.repository.AppUserRepository;
import com.agendamentoestetica.identity.repository.UserSessionRepository;
import com.agendamentoestetica.identity.repository.UserTokenRepository;
import com.agendamentoestetica.shared.enums.ErrorCode;
import com.agendamentoestetica.shared.exception.ApiException;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PasswordService {

    private final AppUserRepository users;
    private final UserTokenRepository links;
    private final UserSessionRepository sessions;
    private final PasswordEncoder encoder;
    private final AttemptLimiter attempts;
    private final AuditTrail audit;
    private final AuthProperties properties;

    public PasswordService(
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

    public record IssuedLink(String token, Instant expiresAt) {}

    /** Cria um link para definir a senha e invalida os anteriores. O segredo só existe nesta resposta. */
    @Transactional
    public IssuedLink issueLink(UUID userId, UUID auditUnitId) {
        links.invalidateOpen(userId);
        String token = SecretTokens.generate();
        UserToken link = links.save(new UserToken(userId, SecretTokens.hash(token), properties.linkTtl()));
        audit.record(new AuditEntry("user.access_link_issued", "user", userId, auditUnitId, Map.of()));
        return new IssuedLink(token, link.getExpiresAt());
    }

    /** Define a senha com o link e encerra todas as sessões abertas. */
    @Transactional
    public void setWithLink(String token, String newPassword) {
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
    public void change(UUID userId, UUID sessionId, String currentPassword, String newPassword) {
        AppUser user = users.findById(userId).orElseThrow();
        requireCurrent(user, currentPassword);
        replace(user, newPassword, sessionId);
    }

    /** Define outra senha para quem provou de outra forma que é o dono da conta. Encerra todas as sessões. */
    @Transactional
    public void reset(UUID userId, String newPassword) {
        replace(users.findById(userId).orElseThrow(), newPassword, null);
    }

    public void requireCurrent(AppUser user, String password) {
        attempts.countPasswordChange(user.getId());
        if (!encoder.matches(password, user.getPasswordHash())) {
            throw new ApiException(ErrorCode.WRONG_PASSWORD, "A senha atual está incorreta.");
        }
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
