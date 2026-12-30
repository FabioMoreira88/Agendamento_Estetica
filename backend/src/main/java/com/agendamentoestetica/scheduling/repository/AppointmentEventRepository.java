package com.agendamentoestetica.scheduling.repository;

import com.agendamentoestetica.scheduling.entity.AppointmentEvent;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AppointmentEventRepository extends JpaRepository<AppointmentEvent, UUID> {

    List<AppointmentEvent> findByAppointmentIdOrderByOccurredAtAscIdAsc(UUID appointmentId);

    /** O cancelamento de cada agendamento. Há no máximo um, porque ele não se desfaz. */
    List<AppointmentEvent> findByAppointmentIdInAndCancelledByNotNull(Collection<UUID> appointmentIds);
}
