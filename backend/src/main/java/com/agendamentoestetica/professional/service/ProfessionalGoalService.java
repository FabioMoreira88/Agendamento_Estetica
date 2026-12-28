package com.agendamentoestetica.professional.service;

import com.agendamentoestetica.audit.AuditChanges;
import com.agendamentoestetica.audit.AuditEntry;
import com.agendamentoestetica.audit.AuditTrail;
import com.agendamentoestetica.organization.UnitDirectory;
import com.agendamentoestetica.professional.dto.GoalDtos;
import com.agendamentoestetica.professional.entity.Professional;
import com.agendamentoestetica.professional.entity.ProfessionalGoal;
import com.agendamentoestetica.professional.repository.ProfessionalGoalRepository;
import com.agendamentoestetica.shared.exception.ApiException;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Metas mensais. O quanto cada uma foi cumprida aparece no painel gerencial. */
@Service
public class ProfessionalGoalService {

    private final ProfessionalGoalRepository goals;
    private final ProfessionalAccess access;
    private final UnitDirectory units;
    private final AuditTrail audit;

    public ProfessionalGoalService(
            ProfessionalGoalRepository goals, ProfessionalAccess access, UnitDirectory units, AuditTrail audit) {
        this.goals = goals;
        this.access = access;
        this.units = units;
        this.audit = audit;
    }

    /** Muda a meta do mês escolhido em diante. A dos meses que já passaram fica como estava. */
    @Transactional
    public void change(UUID professionalId, GoalDtos.ChangeRequest request) {
        UUID unitId = request.unitId();
        Professional professional = access.require(professionalId, ProfessionalPermissions.MANAGE);
        ProfessionalAccess.requireUnits(ProfessionalPermissions.MANAGE, Set.of(unitId));
        if (!professional.getDetails().unitIds().contains(unitId)) {
            throw ApiException.invalid("Este profissional não atua nesta unidade.");
        }
        YearMonth month = YearMonth.parse(request.month());
        ZoneId zone = ZoneId.of(units.findByIds(List.of(unitId)).getFirst().timeZone());
        if (month.isBefore(YearMonth.now(zone))) {
            throw ApiException.invalid("A meta de um mês que já passou não pode mudar.");
        }

        Optional<ProfessionalGoal> current =
                goals.findFirstByProfessionalIdAndUnitIdAndStartsOnLessThanEqualOrderByStartsOnDesc(
                        professionalId, unitId, month.atDay(1));
        Map<String, Object> before = current.map(ProfessionalGoalService::state).orElseGet(HashMap::new);
        ProfessionalGoal goal = current.filter(found -> found.getStartsOn().equals(month.atDay(1)))
                .orElseGet(() -> new ProfessionalGoal(professionalId, unitId, month));
        goal.change(request.revenue(), request.appointments());
        Map<String, AuditEntry.Change> changes = AuditChanges.between(before, state(goal));
        if (changes.isEmpty()) {
            return;
        }
        goals.saveAndFlush(goal);
        changes.put("goalMonth", new AuditEntry.Change(null, month.toString()));
        audit.record(new AuditEntry("professional.goal_changed", "professional", professionalId, unitId, changes));
    }

    private static Map<String, Object> state(ProfessionalGoal goal) {
        Map<String, Object> state = new LinkedHashMap<>();
        // Sem os zeros à direita, 5000 e 5000,00 contam como o mesmo valor.
        state.put("goalRevenue", goal.getRevenue() == null ? null : goal.getRevenue().stripTrailingZeros());
        state.put("goalAppointments", goal.getAppointments());
        return state;
    }
}
