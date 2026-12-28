package com.agendamentoestetica.scheduling.internal;

import com.agendamentoestetica.scheduling.BookedAppointments;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
class BookedAppointmentsService implements BookedAppointments {

    private final AppointmentRepository appointments;

    BookedAppointmentsService(AppointmentRepository appointments) {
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

    private static BookedAppointment toBooked(Appointment appointment) {
        return new BookedAppointment(
                appointment.getId(),
                appointment.getUnitId(),
                appointment.getClientId(),
                appointment.getStartsAt(),
                appointment.getTotalPrice(),
                appointment.getStatus().isOpen());
    }
}
