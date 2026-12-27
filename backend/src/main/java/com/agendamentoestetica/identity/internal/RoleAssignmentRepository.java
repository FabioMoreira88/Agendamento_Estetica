package com.agendamentoestetica.identity.internal;

import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

interface RoleAssignmentRepository extends JpaRepository<RoleAssignment, UUID> {

    boolean existsByRole(RoleCode role);
}
