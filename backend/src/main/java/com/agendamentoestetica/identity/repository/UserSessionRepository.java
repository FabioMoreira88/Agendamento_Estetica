package com.agendamentoestetica.identity.repository;

import com.agendamentoestetica.identity.entity.UserSession;
import jakarta.persistence.LockModeType;
import java.util.Collection;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface UserSessionRepository extends JpaRepository<UserSession, UUID> {

    /** Bloqueia a linha para que duas renovações simultâneas sejam atendidas uma por vez. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from UserSession s where s.id = :id")
    Optional<UserSession> findLocked(UUID id);

    @Modifying(flushAutomatically = true)
    @Query("""
            update UserSession s set s.revokedAt = instant
            where s.userId = :userId and s.revokedAt is null and (:keepId is null or s.id <> :keepId)""")
    void revokeAll(UUID userId, UUID keepId);

    @Query("select s.id from UserSession s where s.id in :ids and s.revokedAt is null")
    Set<UUID> findNotEnded(Collection<UUID> ids);
}
