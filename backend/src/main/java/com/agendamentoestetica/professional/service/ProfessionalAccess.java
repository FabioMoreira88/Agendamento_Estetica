package com.agendamentoestetica.professional.service;

import com.agendamentoestetica.professional.entity.Professional;
import com.agendamentoestetica.professional.repository.ProfessionalRepository;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.UnitScope;
import com.agendamentoestetica.shared.exception.ApiException;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Component;

/**
 * Quem pode ver e editar qual profissional. O cadastro vale para todas as unidades da pessoa, então só o edita quem
 * gerencia todas elas. Os horários são de cada unidade.
 */
@Component
public class ProfessionalAccess {

    private final ProfessionalRepository professionals;

    public ProfessionalAccess(ProfessionalRepository professionals) {
        this.professionals = professionals;
    }

    /** Quem não pode ver o profissional recebe "não encontrado", para não confirmar que ele existe. */
    public Professional require(UUID id, String permission) {
        UnitScope scope = CurrentUser.requireScope(permission);
        return professionals
                .findById(id)
                .filter(found -> reaches(scope, found.getDetails().unitIds()))
                .orElseThrow(() -> ApiException.notFound("Profissional não encontrado."));
    }

    /** O cadastro de quem chama, quando a pessoa é um profissional ativo. */
    public Optional<Professional> findOwn() {
        return CurrentUser.id().flatMap(professionals::findByUserId).filter(Professional::isActive);
    }

    public boolean canSeeContact(Set<UUID> unitIds) {
        return reaches(CurrentUser.scopeOf(ProfessionalPermissions.MANAGE), unitIds);
    }

    public boolean canEdit(Set<UUID> unitIds) {
        return unitIds.stream().allMatch(CurrentUser.scopeOf(ProfessionalPermissions.MANAGE)::includes);
    }

    public void requireEdit(Set<UUID> unitIds) {
        if (!canEdit(unitIds)) {
            throw ApiException.forbidden("Só quem gerencia todas as unidades deste profissional pode alterá-lo.");
        }
    }

    /** Ninguém coloca ou tira um profissional de uma unidade que não gerencia. */
    public void requireMove(Set<UUID> before, Set<UUID> after) {
        Set<UUID> changed = new HashSet<>(before);
        changed.addAll(after);
        changed.removeIf(unitId -> before.contains(unitId) && after.contains(unitId));
        requireUnits(ProfessionalPermissions.MANAGE, changed);
    }

    public static void requireUnits(String permission, Set<UUID> unitIds) {
        if (!unitIds.stream().allMatch(CurrentUser.requireScope(permission)::includes)) {
            throw ApiException.forbidden("Você não tem permissão nesta unidade.");
        }
    }

    private static boolean reaches(UnitScope scope, Set<UUID> unitIds) {
        return scope.everywhere() || unitIds.stream().anyMatch(scope::includes);
    }
}
