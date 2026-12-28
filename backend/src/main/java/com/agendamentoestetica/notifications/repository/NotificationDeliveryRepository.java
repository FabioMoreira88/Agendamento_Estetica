package com.agendamentoestetica.notifications.repository;

import com.agendamentoestetica.notifications.entity.NotificationDelivery;
import com.agendamentoestetica.notifications.enums.NotificationType;
import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface NotificationDeliveryRepository extends JpaRepository<NotificationDelivery, UUID> {

    /** Pula o que outro processo já está reservando. */
    @Query(value = """
            SELECT * FROM notification_delivery
            WHERE status = 'PENDING' AND next_try_at <= :now
            ORDER BY next_try_at, id LIMIT 1 FOR UPDATE SKIP LOCKED""", nativeQuery = true)
    Optional<NotificationDelivery> findNextForChange(Instant now);

    @Query(value = """
            SELECT * FROM notification_delivery
            WHERE status = 'SENDING' AND claimed_at < :before
            ORDER BY id FOR UPDATE SKIP LOCKED""", nativeQuery = true)
    List<NotificationDelivery> findInterruptedForChange(Instant before);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from NotificationDelivery d where d.id = :id")
    Optional<NotificationDelivery> findForChange(UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select d from NotificationDelivery d where d.notificationId = :notificationId order by d.id")
    List<NotificationDelivery> findByNotificationForChange(UUID notificationId);

    /** Os que esperam a vez e os que ainda podem entrar no lugar de outro canal. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select d from NotificationDelivery d
            where (d.status = PENDING or d.skipReason = OTHER_CHANNEL) and d.notificationId in (
                select n.id from Notification n where n.subjectId = :subjectId and n.type in :types)
            order by d.id""")
    List<NotificationDelivery> findOpenForChange(UUID subjectId, Collection<NotificationType> types);
}
