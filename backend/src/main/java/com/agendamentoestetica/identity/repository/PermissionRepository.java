package com.agendamentoestetica.identity.repository;

import com.agendamentoestetica.identity.entity.Permission;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PermissionRepository extends JpaRepository<Permission, String> {}
