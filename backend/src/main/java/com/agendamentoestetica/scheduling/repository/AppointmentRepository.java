package com.agendamentoestetica.scheduling.repository;

import com.agendamentoestetica.professional.BookedTimes.BookedTime;
import com.agendamentoestetica.scheduling.dto.BookedStart;
import com.agendamentoestetica.scheduling.dto.BusyTime;
import com.agendamentoestetica.scheduling.entity.Appointment;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface AppointmentRepository extends JpaRepository<Appointment, UUID>, JpaSpecificationExecutor<Appointment> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Appointment a where a.id = :id")
    Optional<Appointment> findForChange(UUID id);

    /** Conta os atendimentos em todas as unidades, porque a pessoa é uma só. */
    @Query("""
            select new com.agendamentoestetica.scheduling.dto.BusyTime(i.professionalId, i.startsAt, i.busyUntil)
            from Appointment a join a.items i
            where i.occupies and i.professionalId in :professionalIds
              and i.startsAt < :to and i.busyUntil > :from and a.id <> :ignoredId""")
    List<BusyTime> findBusyProfessionals(
            Collection<UUID> professionalIds, Instant from, Instant to, UUID ignoredId);

    @Query("""
            select new com.agendamentoestetica.scheduling.dto.BusyTime(r.resourceId, r.startsAt, r.busyUntil)
            from Appointment a join a.items i join i.resources r
            where r.occupies and r.resourceId in :resourceIds
              and r.startsAt < :to and r.busyUntil > :from and a.id <> :ignoredId""")
    List<BusyTime> findBusyResources(Collection<UUID> resourceIds, Instant from, Instant to, UUID ignoredId);

    @Query("""
            select count(a) > 0 from Appointment a
            where a.clientId in :clientIds and a.status not in (CANCELLED, NO_SHOW)
              and a.startsAt < :to and a.endsAt > :from and a.id <> :ignoredId""")
    boolean isClientBusy(Collection<UUID> clientIds, Instant from, Instant to, UUID ignoredId);

    @Query("""
            select distinct a.unitId from Appointment a join a.items i
            where a.clientId = :clientId and i.professionalId = :professionalId
              and a.status not in (CANCELLED, NO_SHOW)""")
    List<UUID> findUnitsWhereAttends(UUID clientId, UUID professionalId);

    @Query("""
            select distinct a.clientId from Appointment a join a.items i
            where i.professionalId = :professionalId and a.status not in (CANCELLED, NO_SHOW)
              and (:everywhere = true or a.unitId in :unitIds)""")
    Set<UUID> findClientsOf(UUID professionalId, boolean everywhere, Collection<UUID> unitIds);

    @Query("""
            select new com.agendamentoestetica.scheduling.dto.BookedStart(a.startsAt, a.status)
            from Appointment a
            where a.unitId = :unitId and a.status not in (CANCELLED, NO_SHOW)
              and a.startsAt >= :from and a.startsAt < :to
              and (:everyone = true
                or exists (select 1 from a.items i where i.professionalId = :professionalId))""")
    List<BookedStart> findStarts(UUID unitId, boolean everyone, UUID professionalId, Instant from, Instant to);

    @Query("""
            select new com.agendamentoestetica.professional.BookedTimes$BookedTime(a.id, i.startsAt, i.endsAt)
            from Appointment a join a.items i
            where a.unitId = :unitId and a.status in (PENDING, CONFIRMED) and i.endsAt > :from
              and (:wholeUnit = true or i.professionalId = :professionalId)""")
    List<BookedTime> findUpcoming(UUID unitId, boolean wholeUnit, UUID professionalId, Instant from);

    @Query("""
            select a from Appointment a
            where a.unitId = :unitId and a.status in (PENDING, CONFIRMED)
              and a.startsAt > :after and a.startsAt <= :until
            order by a.startsAt, a.id""")
    List<Appointment> findOpenStarting(UUID unitId, Instant after, Instant until);

    boolean existsByClientId(UUID clientId);

    /** O que ainda vai acontecer ou está acontecendo. */
    @Query("""
            select a from Appointment a
            where a.clientId in :clientIds and a.status in (PENDING, CONFIRMED, IN_PROGRESS) and a.endsAt > :now""")
    Page<Appointment> findUpcoming(Collection<UUID> clientIds, Instant now, Pageable pageable);

    @Query("""
            select a from Appointment a
            where a.clientId in :clientIds
              and (a.status not in (PENDING, CONFIRMED, IN_PROGRESS) or a.endsAt <= :now)""")
    Page<Appointment> findPast(Collection<UUID> clientIds, Instant now, Pageable pageable);

    /** Pedidos que passaram do horário sem resposta não contam. */
    @Query("""
            select count(a) from Appointment a
            where a.clientId in :clientIds and a.requestedAt is not null and a.startsAt > :now""")
    long countRequested(Collection<UUID> clientIds, Instant now);

    @Query("select count(a) from Appointment a where a.clientId in :clientIds and a.status in (PENDING, CONFIRMED)")
    long countOpen(Collection<UUID> clientIds);
}
