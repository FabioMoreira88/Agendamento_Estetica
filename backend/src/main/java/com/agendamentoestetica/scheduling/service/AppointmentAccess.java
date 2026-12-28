package com.agendamentoestetica.scheduling.service;

import com.agendamentoestetica.professional.ProfessionalDirectory;
import com.agendamentoestetica.scheduling.entity.Appointment;
import com.agendamentoestetica.scheduling.enums.AppointmentStatus;
import com.agendamentoestetica.scheduling.repository.AppointmentRepository;
import com.agendamentoestetica.shared.CurrentUser;
import com.agendamentoestetica.shared.UnitScope;
import com.agendamentoestetica.shared.exception.ApiException;
import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;

/** Quem vê e altera cada agendamento. O profissional alcança só os que têm um serviço seu. */
@Component
public class AppointmentAccess {

    public static final String READ = "appointment:read";
    public static final String MANAGE = "appointment:manage";
    private static final String OWN = "appointment:own";

    private static final Set<AppointmentStatus> ATTENDANCE =
            EnumSet.of(AppointmentStatus.IN_PROGRESS, AppointmentStatus.COMPLETED);

    private final ProfessionalDirectory professionals;
    private final AppointmentRepository appointments;

    public AppointmentAccess(ProfessionalDirectory professionals, AppointmentRepository appointments) {
        this.professionals = professionals;
        this.appointments = appointments;
    }

    /**
     * Alcance de quem faz a chamada.
     *
     * @param professionalId profissional ligado ao usuário, ou nulo
     */
    public record Reach(UnitScope read, UnitScope manage, UnitScope own, UUID professionalId) {

        public boolean sees(Appointment appointment) {
            return read.includes(appointment.getUnitId()) || attends(appointment);
        }

        public boolean attends(Appointment appointment) {
            return professionalId != null
                    && own.includes(appointment.getUnitId())
                    && appointment.isAttendedBy(professionalId);
        }

        public Set<AppointmentStatus> permitted(Appointment appointment) {
            if (manage.includes(appointment.getUnitId())) {
                return EnumSet.allOf(AppointmentStatus.class);
            }
            return attends(appointment) ? ATTENDANCE : EnumSet.noneOf(AppointmentStatus.class);
        }
    }

    public Reach reach() {
        UnitScope read = CurrentUser.scopeOf(READ);
        UnitScope own = CurrentUser.scopeOf(OWN);
        if (read.isEmpty() && own.isEmpty()) {
            throw new AccessDeniedException(READ);
        }
        Optional<UUID> professionalId =
                own.isEmpty() ? Optional.empty() : CurrentUser.id().flatMap(professionals::findByUser);
        return new Reach(read, CurrentUser.scopeOf(MANAGE), own, professionalId.orElse(null));
    }

    /** Quem não pode ver o agendamento recebe "não encontrado", para não confirmar que ele existe. */
    public Appointment require(UUID id) {
        Reach reach = reach();
        return appointments
                .findById(id)
                .filter(reach::sees)
                .orElseThrow(() -> ApiException.notFound("Agendamento não encontrado."));
    }

    public static void requireManage(UUID unitId) {
        if (!CurrentUser.requireScope(MANAGE).includes(unitId)) {
            throw ApiException.forbidden("Você não tem permissão nesta unidade.");
        }
    }
}
