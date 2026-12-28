package com.agendamentoestetica.identity.service;

import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.identity.config.AuthProperties;
import com.agendamentoestetica.identity.entity.AppUser;
import com.agendamentoestetica.identity.entity.UserSession;
import com.agendamentoestetica.identity.enums.ClientType;
import com.agendamentoestetica.identity.repository.AppUserRepository;
import com.agendamentoestetica.identity.repository.UserSessionRepository;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Cria, renova e encerra sessões. O refresh token tem o formato {@code <id da sessão>.<segredo>}. */
@Service
public class SessionService {

    private static final Logger log = LoggerFactory.getLogger(SessionService.class);
    private static final int USER_AGENT_LENGTH = 255;

    private final UserSessionRepository sessions;
    private final AppUserRepository users;
    private final AccessTokens accessTokens;
    private final AuditTrail audit;
    private final AuthProperties properties;

    public SessionService(
            UserSessionRepository sessions,
            AppUserRepository users,
            AccessTokens accessTokens,
            AuditTrail audit,
            AuthProperties properties) {
        this.sessions = sessions;
        this.users = users;
        this.accessTokens = accessTokens;
        this.audit = audit;
        this.properties = properties;
    }

    /** @param refreshToken nulo quando o cliente deve continuar com o que já recebeu */
    public record Tokens(ClientType client, String accessToken, String refreshToken) {}

    @Transactional
    public Tokens start(UUID userId, ClientType client, String userAgent) {
        String secret = SecretTokens.generate();
        String agent = userAgent == null || userAgent.length() <= USER_AGENT_LENGTH
                ? userAgent
                : userAgent.substring(0, USER_AGENT_LENGTH);
        UserSession session = sessions.save(
                new UserSession(userId, client, agent, SecretTokens.hash(secret), properties.sessionTtl()));
        audit.recordAs(userId, new AuditEntry("auth.login", "user", userId, null, Map.of()));
        return tokens(session, secret);
    }

    /** Vazio quando a sessão não vale mais. Não lança exceção, para que o encerramento por reuso seja gravado. */
    @Transactional
    public Optional<Tokens> refresh(String refreshToken) {
        Optional<Presented> presented = Presented.parse(refreshToken);
        UserSession session =
                presented.flatMap(token -> sessions.findLocked(token.sessionId())).orElse(null);
        if (session == null || !session.isUsable() || !isActive(session.getUserId())) {
            return Optional.empty();
        }
        String secret = presented.get().secret();
        if (SecretTokens.matches(secret, session.getRefreshTokenHash())) {
            String next = SecretTokens.generate();
            session.rotate(SecretTokens.hash(next), properties.sessionTtl());
            return Optional.of(tokens(session, next));
        }
        if (SecretTokens.matches(secret, session.getPreviousTokenHash())) {
            if (session.rotatedWithin(properties.refreshGrace())) {
                return Optional.of(new Tokens(session.getClient(), accessTokens.issue(session), null));
            }
            log.warn("Refresh token antigo reutilizado; sessão {} encerrada", session.getId());
            session.revoke();
        }
        return Optional.empty();
    }

    @Transactional
    public void end(String refreshToken) {
        Presented.parse(refreshToken)
                .ifPresent(token -> sessions.findLocked(token.sessionId())
                        .filter(session -> SecretTokens.matches(token.secret(), session.getRefreshTokenHash())
                                || SecretTokens.matches(token.secret(), session.getPreviousTokenHash()))
                        .ifPresent(UserSession::revoke));
    }

    private boolean isActive(UUID userId) {
        return users.findById(userId).filter(AppUser::isActive).isPresent();
    }

    private Tokens tokens(UserSession session, String secret) {
        return new Tokens(session.getClient(), accessTokens.issue(session), session.getId() + "." + secret);
    }

    private record Presented(UUID sessionId, String secret) {

        static Optional<Presented> parse(String token) {
            int dot = token == null ? -1 : token.indexOf('.');
            if (dot < 0) {
                return Optional.empty();
            }
            try {
                return Optional.of(new Presented(UUID.fromString(token.substring(0, dot)), token.substring(dot + 1)));
            } catch (IllegalArgumentException ex) {
                return Optional.empty();
            }
        }
    }
}
