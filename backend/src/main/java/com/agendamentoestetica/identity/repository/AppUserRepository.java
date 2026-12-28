package com.agendamentoestetica.identity.repository;

import com.agendamentoestetica.identity.entity.AppUser;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface AppUserRepository extends JpaRepository<AppUser, UUID>, JpaSpecificationExecutor<AppUser> {

    /**
     * Ignora maiúsculas e minúsculas. O cast é necessário: sem ele o PostgreSQL compara a coluna citext como texto
     * comum.
     */
    @Query(value = "SELECT * FROM app_user WHERE email = CAST(:email AS citext)", nativeQuery = true)
    Optional<AppUser> findByEmail(String email);
}
