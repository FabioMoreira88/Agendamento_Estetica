package com.agendamentoestetica.scheduling.service;

import com.agendamentoestetica.scheduling.BookedAppointments;
import com.agendamentoestetica.scheduling.entity.Appointment;
import com.agendamentoestetica.scheduling.entity.AppointmentItem;
import com.agendamentoestetica.scheduling.repository.AppointmentRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BookedAppointmentsService implements BookedAppointments {

    private final AppointmentRepository appointments;

    public BookedAppointmentsService(AppointmentRepository appointments) {
        this.appointments = appointments;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<BookedAppointment> find(UUID id) {
        return appointments.findById(id).map(BookedAppointmentsService::toBooked);
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<BookedAppointment> findForChange(UUID id) {
        return appointments.findForChange(id).map(BookedAppointmentsService::toBooked);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookedAppointment> findUpcoming(UUID unitId, Instant after, Instant until) {
        return appointments.findOpenStarting(unitId, after, until).stream()
                .map(BookedAppointmentsService::toBooked)
                .toList();
    }

    static BookedAppointment toBooked(Appointment appointment) {
        return new BookedAppointment(
                appointment.getId(),
                appointment.getUnitId(),
                appointment.getClientId(),
                appointment.getStartsAt(),
                appointment.getTotalPrice(),
                appointment.getItems().stream().map(AppointmentItem::getServiceId).toList(),
                appointment.getStatus().isOpen(),
                appointment.getRequestedAt() != null);
    }
}
