package com.agendamentoestetica.sales.internal;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface DepositPolicyRepository extends JpaRepository<DepositPolicy, UUID> {}
