package com.agendamentoestetica.push.repository;

import com.agendamentoestetica.push.entity.PushDevice;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface PushDeviceRepository extends JpaRepository<PushDevice, UUID> {

    List<PushDevice> findByUserId(UUID userId);

    /** O aplicativo repete o registro a cada abertura, às vezes duas vezes ao mesmo tempo. */
    @Modifying
    @Query(value = """
            INSERT INTO push_device (session_id, user_id, token) VALUES (:sessionId, :userId, :token)
            ON CONFLICT (session_id) DO UPDATE SET token = excluded.token""", nativeQuery = true)
    void put(UUID sessionId, UUID userId, String token);

    /** O mesmo celular pode ter sido de outra conta, que não deve mais avisar nele. */
    @Modifying
    @Query("delete from PushDevice d where d.token = :token and d.sessionId <> :sessionId")
    void deleteFromOthers(String token, UUID sessionId);

    @Modifying
    @Query("delete from PushDevice d where d.sessionId = :sessionId")
    void deleteBySession(UUID sessionId);

    @Modifying
    @Query("delete from PushDevice d where d.userId = :userId")
    void deleteByUser(UUID userId);

    @Modifying
    @Query("delete from PushDevice d where d.token in :tokens")
    void deleteByTokens(Collection<String> tokens);
}
