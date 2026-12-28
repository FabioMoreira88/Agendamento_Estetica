package com.agendamentoestetica.identity.repository;

import com.agendamentoestetica.identity.entity.RoleAssignment;
import com.agendamentoestetica.identity.enums.RoleCode;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface RoleAssignmentRepository extends JpaRepository<RoleAssignment, UUID> {

    boolean existsByRole(RoleCode role);

    List<RoleAssignment> findByUserId(UUID userId);

    List<RoleAssignment> findByUserIdIn(Collection<UUID> userIds);

    /** Enfileira as remoções de administradores, para que duas simultâneas não deixem a empresa sem nenhum. */
    @Query(value = "SELECT code FROM role WHERE code = 'ADMIN' FOR UPDATE", nativeQuery = true)
    String lockAdmins();

    @Query("""
            select count(u) from AppUser u
            where u.active and u.id <> :userId
              and exists (select 1 from RoleAssignment a where a.userId = u.id and a.role = ADMIN)""")
    long countOtherActiveAdmins(UUID userId);
}
