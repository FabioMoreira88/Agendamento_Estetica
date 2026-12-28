package com.agendamentoestetica.client.repository;

import com.agendamentoestetica.client.entity.ClientAccount;
import jakarta.persistence.LockModeType;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface ClientAccountRepository extends JpaRepository<ClientAccount, UUID> {

    interface Match {
        UUID getUserId();

        UUID getAccountClientId();

        UUID getClientId();

        boolean getSameEmail();

        boolean getSamePhone();
    }

    List<ClientAccount> findByUserIdOrderByLinkedAtAsc(UUID userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from ClientAccount a where a.userId = :userId order by a.linkedAt")
    List<ClientAccount> findByUserForChange(UUID userId);

    /** Cadastros ativos e sem conta com o mesmo e-mail ou telefone de uma conta, que ninguém conferiu ainda. */
    @Query(value = """
            SELECT a.user_id AS userId, a.client_id AS accountClientId, other.id AS clientId,
                coalesce(lower(other.email) = lower(own.email), false) AS sameEmail,
                coalesce(own.phone_digits IN (other.phone_digits, other.whatsapp_digits), false) AS samePhone
            FROM client_account a
            JOIN client own ON own.id = a.client_id
            JOIN client other ON other.id <> own.id AND other.active
                AND (lower(other.email) = lower(own.email) OR other.phone_digits = own.phone_digits
                    OR other.whatsapp_digits = own.phone_digits)
            WHERE a.linked_by IS NULL AND own.active
                AND NOT EXISTS (SELECT 1 FROM client_account linked WHERE linked.client_id = other.id)
                AND NOT EXISTS (SELECT 1 FROM client_account second
                    WHERE second.user_id = a.user_id AND second.linked_by IS NOT NULL)
                AND NOT EXISTS (SELECT 1 FROM client_account_rejection r
                    WHERE r.user_id = a.user_id AND r.client_id = other.id)
            ORDER BY a.linked_at, a.client_id, other.id
            LIMIT :limit""", nativeQuery = true)
    List<Match> findMatches(int limit);

    @Modifying
    @Query(value = """
            INSERT INTO client_account_rejection (user_id, client_id, rejected_at, rejected_by)
            VALUES (:userId, :clientId, now(), :actorId) ON CONFLICT DO NOTHING""", nativeQuery = true)
    void reject(UUID userId, UUID clientId, UUID actorId);
}
