package com.agendamentoestetica.client.repository;

import com.agendamentoestetica.client.entity.Client;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface ClientRepository extends JpaRepository<Client, UUID>, JpaSpecificationExecutor<Client> {

    Optional<Client> findByCpf(String cpf);

    @Query("SELECT c FROM Client c WHERE lower(c.email) = lower(:email)")
    Optional<Client> findByEmail(String email);

    @Query("SELECT c FROM Client c WHERE c.phoneDigits = :digits OR c.whatsappDigits = :digits ORDER BY c.name")
    List<Client> findByAnyPhone(String digits);
}
