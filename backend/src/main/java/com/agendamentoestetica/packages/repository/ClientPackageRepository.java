package com.agendamentoestetica.packages.repository;

import com.agendamentoestetica.packages.entity.ClientPackage;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface ClientPackageRepository
        extends JpaRepository<ClientPackage, UUID>, JpaSpecificationExecutor<ClientPackage> {

    Optional<ClientPackage> findByRequestId(UUID requestId);

    /**
     * Um pacote só vale na unidade que o vendeu.
     *
     * @return só os ids, para que o pacote seja lido depois de a conta dele ficar travada
     */
    @Query("""
            select p.id from ClientPackage p
            where p.unitId = :unitId and p.clientId = :clientId and p.cancelledAt is null and p.soldOn <= :day
                and p.expiresOn >= :day
                and exists (select 1 from p.items i where i.serviceId in :serviceIds and i.used < i.sessions)
            order by p.id""")
    List<UUID> findUsable(UUID unitId, UUID clientId, LocalDate day, Collection<UUID> serviceIds);

    List<ClientPackage> findByUnitIdAndCancelledAtIsNullAndExpiresOnBetweenOrderByExpiresOnAscIdAsc(
            UUID unitId, LocalDate from, LocalDate to);

    List<ClientPackage> findByClientIdInOrderBySoldOnDescIdDesc(Collection<UUID> clientIds);

    boolean existsByClientId(UUID clientId);
}
