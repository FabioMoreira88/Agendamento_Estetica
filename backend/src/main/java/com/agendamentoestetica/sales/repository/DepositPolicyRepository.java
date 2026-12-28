package com.agendamentoestetica.sales.repository;

import com.agendamentoestetica.sales.entity.DepositPolicy;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DepositPolicyRepository extends JpaRepository<DepositPolicy, UUID> {}
