package com.agendamentoestetica.identity.service;

import com.agendamentoestetica.identity.dto.UserDtos;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.UnitScope;
import com.agendamentoestetica.shared.exception.ApiException;
import java.util.Collection;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Quem pode ver e editar quem. O administrador pode tudo. Os demais só editam quem atua exclusivamente nas suas
 * unidades e não é gerente nem administrador, porque nome, senha e status valem para todas as unidades da pessoa.
 */
@Component
public class UserAccessPolicy {

    public boolean canSee(Collection<UserDtos.RoleInUnit> roles) {
        UnitScope scope = CurrentUser.scopeOf("user:read");
        return scope.everywhere() || roles.stream().anyMatch(role -> scope.includes(role.unitId()));
    }

    public boolean canManage(UUID userId, Collection<UserDtos.RoleInUnit> roles) {
        UnitScope scope = CurrentUser.scopeOf("user:manage");
        if (scope.isEmpty() || isSelf(userId)) {
            return false;
        }
        return CurrentUser.isAdmin()
                || (!roles.isEmpty()
                        && roles.stream()
                                .allMatch(role -> !role.role().isPrivileged() && scope.includes(role.unitId())));
    }

    public void requireManage(UUID userId, Collection<UserDtos.RoleInUnit> roles) {
        CurrentUser.requireScope("user:manage");
        if (isSelf(userId)) {
            throw ApiException.forbidden("Use a página do seu perfil para alterar os seus dados.");
        }
        if (!canManage(userId, roles)) {
            throw ApiException.forbidden("Só um administrador pode alterar este usuário.");
        }
    }

    /** Impede que alguém dê a outra pessoa um acesso maior que o próprio alcance. */
    public void requireGrant(Collection<UserDtos.RoleInUnit> roles) {
        UnitScope scope = CurrentUser.requireScope("user:manage");
        if (CurrentUser.isAdmin()) {
            return;
        }
        if (roles.stream().anyMatch(role -> role.role().isPrivileged())) {
            throw ApiException.forbidden("Só um administrador pode dar este perfil.");
        }
        if (!roles.stream().allMatch(role -> scope.includes(role.unitId()))) {
            throw ApiException.forbidden("Você só pode dar acesso às suas unidades.");
        }
    }

    private static boolean isSelf(UUID userId) {
        return CurrentUser.id().filter(userId::equals).isPresent();
    }
}
