package com.agendamentoestetica.commission.service;

import com.agendamentoestetica.organization.UnitFilters;
import com.agendamentoestetica.professional.ProfessionalDirectory;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.UnitScope;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

/** Quem vê cada comissão. O profissional alcança só as suas. */
@Component
public class CommissionAccess {

    public static final String MANAGE = "commission:manage";
    private static final String OWN = "commission:own";

    private final ProfessionalDirectory professionals;

    public CommissionAccess(ProfessionalDirectory professionals) {
        this.professionals = professionals;
    }

    /**
     * Alcance de quem faz a chamada.
     *
     * @param professionalId profissional ligado ao usuário, ou nulo
     */
    public record Reach(UnitScope manage, UnitScope own, UUID professionalId) {

        public boolean sees(UUID unitId, UUID ownerId) {
            return manage.includes(unitId) || (ownerId.equals(professionalId) && own.includes(unitId));
        }

        /** Para registros com unidade e profissional. */
        public <T> Specification<T> toSpecification() {
            return (record, query, cb) -> cb.or(
                    UnitFilters.inScope(record.get("unitId"), manage, cb),
                    professionalId == null
                            ? cb.disjunction()
                            : cb.and(
                                    cb.equal(record.get("professionalId"), professionalId),
                                    UnitFilters.inScope(record.get("unitId"), own, cb)));
        }
    }

    public Reach reach() {
        UnitScope manage = CurrentUser.scopeOf(MANAGE);
        UnitScope own = CurrentUser.scopeOf(OWN);
        if (manage.isEmpty() && own.isEmpty()) {
            throw new AccessDeniedException(MANAGE);
        }
        Optional<UUID> professionalId =
                own.isEmpty() ? Optional.empty() : CurrentUser.id().flatMap(professionals::findByUser);
        return new Reach(manage, own, professionalId.orElse(null));
    }
}
