package com.agendamentoestetica.notifications.repository;

import com.agendamentoestetica.notifications.entity.Notification;
import com.agendamentoestetica.notifications.enums.NotificationType;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface NotificationRepository
        extends JpaRepository<Notification, UUID>, JpaSpecificationExecutor<Notification> {

    /** Dos assuntos informados, os que já tiveram algum destes avisos a partir de um instante. */
    @Query("""
            select n.subjectId from Notification n
            where n.subjectId = :subjectId and n.type in :types and n.createdAt >= :since""")
    List<UUID> findNotified(UUID subjectId, Collection<NotificationType> types, Instant since);
}
