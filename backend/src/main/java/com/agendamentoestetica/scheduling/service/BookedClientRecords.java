package com.agendamentoestetica.scheduling.service;

import com.agendamentoestetica.client.ClientRecords;
import com.agendamentoestetica.scheduling.repository.AppointmentRepository;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class BookedClientRecords implements ClientRecords {

    private final AppointmentRepository appointments;

    public BookedClientRecords(AppointmentRepository appointments) {
        this.appointments = appointments;
    }

    @Override
    public boolean has(UUID clientId) {
        return appointments.existsByClientId(clientId);
    }
}
