package com.agendamentoestetica.identity.repository;

import com.agendamentoestetica.identity.entity.UserToken;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface UserTokenRepository extends JpaRepository<UserToken, UUID> {

    Optional<UserToken> findByTokenHash(String tokenHash);

    /** Devolve 1 só para a primeira chamada, mesmo que duas cheguem ao mesmo tempo. */
    @Modifying(flushAutomatically = true)
    @Query("""
            update UserToken t set t.usedAt = instant
            where t.tokenHash = :tokenHash and t.usedAt is null and t.expiresAt > instant""")
    int consume(String tokenHash);

    @Modifying(flushAutomatically = true)
    @Query("update UserToken t set t.usedAt = instant where t.userId = :userId and t.usedAt is null")
    void invalidateOpen(UUID userId);
}
