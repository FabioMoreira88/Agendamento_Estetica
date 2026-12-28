package com.agendamentoestetica.identity.repository;

import com.agendamentoestetica.identity.entity.Role;
import com.agendamentoestetica.identity.enums.RoleCode;
import org.springframework.data.jpa.repository.JpaRepository;

public interface RoleRepository extends JpaRepository<Role, RoleCode> {}
