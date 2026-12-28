package com.agendamentoestetica.scheduling.service;

import com.agendamentoestetica.audit.EntityNames;
import com.agendamentoestetica.client.ClientDirectory;
import com.agendamentoestetica.client.ClientSummary;
import com.agendamentoestetica.scheduling.entity.Appointment;
import com.agendamentoestetica.scheduling.repository.AppointmentRepository;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

/** Na auditoria, o agendamento aparece com o nome do cliente. */
@Component
public class AppointmentNames implements EntityNames {

    private final AppointmentRepository appointments;
    private final ClientDirectory clients;

    public AppointmentNames(AppointmentRepository appointments, ClientDirectory clients) {
        this.appointments = appointments;
        this.clients = clients;
    }

    @Override
    public String entityType() {
        return "appointment";
    }

    @Override
    public Map<UUID, String> findNames(Collection<UUID> ids) {
        List<Appointment> found = appointments.findAllById(ids);
        Map<UUID, String> names = clients
                .findByIds(found.stream().map(Appointment::getClientId).collect(Collectors.toSet()))
                .stream()
                .collect(Collectors.toMap(ClientSummary::id, ClientSummary::name));
        return found.stream()
                .collect(Collectors.toMap(
                        Appointment::getId, appointment -> names.get(appointment.getClientId())));
    }
}
