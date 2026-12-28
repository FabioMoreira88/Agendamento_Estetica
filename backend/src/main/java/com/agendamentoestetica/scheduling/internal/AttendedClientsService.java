package com.agendamentoestetica.scheduling.internal;

import com.agendamentoestetica.professional.ProfessionalDirectory;
import com.agendamentoestetica.scheduling.AttendedClients;
import com.agendamentoestetica.shared.UnitScope;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class AttendedClientsService implements AttendedClients {

    private final AppointmentRepository appointments;
    private final ProfessionalDirectory professionals;

    AttendedClientsService(AppointmentRepository appointments, ProfessionalDirectory professionals) {
        this.appointments = appointments;
        this.professionals = professionals;
    }

    @Override
    public boolean isAttendedBy(UUID clientId, UUID userId, UnitScope units) {
        return professionals
                .findByUser(userId)
                .map(professionalId -> appointments.findUnitsWhereAttends(clientId, professionalId).stream()
                        .anyMatch(units::includes))
                .orElse(false);
    }
}
