package com.agendamentoestetica.identity.service;

import com.agendamentoestetica.identity.SessionDirectory;
import com.agendamentoestetica.identity.repository.UserSessionRepository;
import java.util.Collection;
import java.util.Set;
import java.util.UUID;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SessionDirectoryService implements SessionDirectory {

    private final UserSessionRepository sessions;

    public SessionDirectoryService(UserSessionRepository sessions) {
        this.sessions = sessions;
    }

    @Override
    public UUID requireCurrentId() {
        if (SecurityContextHolder.getContext().getAuthentication() instanceof JwtAuthenticationToken authentication) {
            return UUID.fromString(authentication.getToken().getClaimAsString(AccessTokens.SESSION_CLAIM));
        }
        throw new AccessDeniedException(AccessTokens.SESSION_CLAIM);
    }

    @Override
    @Transactional(readOnly = true)
    public Set<UUID> findNotEnded(Collection<UUID> ids) {
        return sessions.findNotEnded(ids);
    }
}
