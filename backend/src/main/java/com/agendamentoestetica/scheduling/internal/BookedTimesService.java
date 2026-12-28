package com.agendamentoestetica.scheduling.internal;

import com.agendamentoestetica.professional.BookedTimes;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class BookedTimesService implements BookedTimes {

    private final AppointmentRepository appointments;

    BookedTimesService(AppointmentRepository appointments) {
        this.appointments = appointments;
    }

    @Override
    public List<BookedTime> findUpcoming(UUID unitId, UUID professionalId, Instant from) {
        boolean wholeUnit = professionalId == null;
        return appointments.findUpcoming(unitId, wholeUnit, wholeUnit ? DayAgendaReader.NONE : professionalId, from);
    }
}
