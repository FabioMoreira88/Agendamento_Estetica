package com.agendamentoestetica.sales.internal;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface CreditEntryRepository extends JpaRepository<CreditEntry, UUID> {

    List<CreditEntry> findByClientIdOrderByOccurredAtDescIdDesc(UUID clientId);

    Optional<CreditEntry> findByRequestId(UUID requestId);

    @Query("select coalesce(sum(e.amount), 0) from CreditEntry e where e.clientId = :clientId")
    BigDecimal findBalance(UUID clientId);
}
