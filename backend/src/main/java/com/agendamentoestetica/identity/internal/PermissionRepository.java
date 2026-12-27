package com.agendamentoestetica.identity.internal;

import org.springframework.data.jpa.repository.JpaRepository;

interface PermissionRepository extends JpaRepository<Permission, String> {}
