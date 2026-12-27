package com.agendamentoestetica.identity.internal;

import org.springframework.data.jpa.repository.JpaRepository;

interface RoleRepository extends JpaRepository<Role, RoleCode> {}
