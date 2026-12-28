package com.agendamentoestetica.shared;

import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

/** Usuário autenticado na chamada atual. O nome da autenticação é sempre o id do usuário. */
public final class CurrentUser {

    /** Presente só em quem tem o perfil Administrador. */
    public static final String ADMIN_AUTHORITY = "ROLE_ADMIN";

    /** Presente só em quem tem o perfil Cliente. Ele não tem permissões: só alcança o que é dele. */
    public static final String CLIENT_AUTHORITY = "ROLE_CLIENT";

    private static final char UNIT_SEPARATOR = '@';

    private CurrentUser() {}

    /** Autorização restrita a uma unidade. A forma sem unidade vale na empresa inteira. */
    public static String unitAuthority(String permission, UUID unitId) {
        return permission + UNIT_SEPARATOR + unitId;
    }

    public static boolean isAdmin() {
        return authorities().anyMatch(ADMIN_AUTHORITY::equals);
    }

    /** O id de quem usa a área do cliente. Recusa a chamada de quem não é cliente. */
    public static UUID requireClient() {
        if (authorities().noneMatch(CLIENT_AUTHORITY::equals)) {
            throw new AccessDeniedException(CLIENT_AUTHORITY);
        }
        return id().orElseThrow();
    }

    public static UnitScope scopeOf(String permission) {
        String prefix = permission + UNIT_SEPARATOR;
        return new UnitScope(
                authorities().anyMatch(permission::equals),
                authorities()
                        .filter(authority -> authority.startsWith(prefix))
                        .map(authority -> UUID.fromString(authority.substring(prefix.length())))
                        .collect(Collectors.toUnmodifiableSet()));
    }

    /** Recusa a chamada de quem não tem a permissão em nenhuma unidade. */
    public static UnitScope requireScope(String permission) {
        UnitScope scope = scopeOf(permission);
        if (scope.isEmpty()) {
            throw new AccessDeniedException(permission);
        }
        return scope;
    }

    private static Stream<String> authorities() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication == null
                ? Stream.empty()
                : authentication.getAuthorities().stream().map(GrantedAuthority::getAuthority);
    }

    /** Vazio quando a ação parte do próprio sistema. */
    public static Optional<UUID> id() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication instanceof AnonymousAuthenticationToken) {
            return Optional.empty();
        }
        return Optional.of(UUID.fromString(authentication.getName()));
    }
}
