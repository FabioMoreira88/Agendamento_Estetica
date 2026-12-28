package com.agendamentoestetica.professional.internal;

import com.agendamentoestetica.shared.ApiException;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.UnitScope;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Quem pode ver e editar qual profissional. O cadastro vale para todas as unidades da pessoa, então só o edita quem
 * gerencia todas elas. Os horários são de cada unidade.
 */
@Component
class ProfessionalAccess {

    private final ProfessionalRepository professionals;

    ProfessionalAccess(ProfessionalRepository professionals) {
        this.professionals = professionals;
    }

    /** Quem não pode ver o profissional recebe "não encontrado", para não confirmar que ele existe. */
    Professional require(UUID id, String permission) {
        UnitScope scope = CurrentUser.requireScope(permission);
        return professionals
                .findById(id)
                .filter(found -> reaches(scope, found.getDetails().unitIds()))
                .orElseThrow(() -> ApiException.notFound("Profissional não encontrado."));
    }

    boolean canSeeContact(Set<UUID> unitIds) {
        return reaches(CurrentUser.scopeOf(ProfessionalPermissions.MANAGE), unitIds);
    }

    boolean canEdit(Set<UUID> unitIds) {
        return unitIds.stream().allMatch(CurrentUser.scopeOf(ProfessionalPermissions.MANAGE)::includes);
    }

    void requireEdit(Set<UUID> unitIds) {
        if (!canEdit(unitIds)) {
            throw ApiException.forbidden("Só quem gerencia todas as unidades deste profissional pode alterá-lo.");
        }
    }

    /** Ninguém coloca ou tira um profissional de uma unidade que não gerencia. */
    void requireMove(Set<UUID> before, Set<UUID> after) {
        Set<UUID> changed = new HashSet<>(before);
        changed.addAll(after);
        changed.removeIf(unitId -> before.contains(unitId) && after.contains(unitId));
        requireUnits(ProfessionalPermissions.MANAGE, changed);
    }

    static void requireUnits(String permission, Set<UUID> unitIds) {
        if (!unitIds.stream().allMatch(CurrentUser.requireScope(permission)::includes)) {
            throw ApiException.forbidden("Você não tem permissão nesta unidade.");
        }
    }

    private static boolean reaches(UnitScope scope, Set<UUID> unitIds) {
        return scope.everywhere() || unitIds.stream().anyMatch(scope::includes);
    }
}
