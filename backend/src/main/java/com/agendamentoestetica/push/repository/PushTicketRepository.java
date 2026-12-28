package com.agendamentoestetica.push.repository;

import com.agendamentoestetica.push.entity.PushTicket;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface PushTicketRepository extends JpaRepository<PushTicket, String> {

    List<PushTicket> findBySentAtLessThanEqualOrderBySentAtAscIdAsc(Instant before, Limit limit);

    boolean existsByMessageId(UUID messageId);

    @Modifying
    @Query("delete from PushTicket t where t.id in :ids")
    int deleteByIds(Collection<String> ids);

    @Modifying
    @Query("delete from PushTicket t where t.messageId in :messageIds")
    void deleteByMessages(Collection<UUID> messageIds);

    @Modifying
    @Query("delete from PushTicket t where t.sentAt < :before")
    void deleteOlderThan(Instant before);
}
