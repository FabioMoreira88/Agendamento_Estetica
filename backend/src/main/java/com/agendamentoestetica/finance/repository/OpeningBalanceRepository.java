package com.agendamentoestetica.finance.repository;

import com.agendamentoestetica.finance.entity.OpeningBalance;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OpeningBalanceRepository extends JpaRepository<OpeningBalance, UUID> {}
