package com.agendamentoestetica.sales.repository;

import com.agendamentoestetica.sales.entity.Sale;
import jakarta.persistence.LockModeType;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface SaleRepository extends JpaRepository<Sale, UUID>, JpaSpecificationExecutor<Sale> {

    record PriceTotal(BigDecimal prices, BigDecimal discounts) {}

    /** Quem mexe em valores espera a vez, para que dois pagamentos ao mesmo tempo não passem do total. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Sale s where s.id = :id")
    Optional<Sale> findForChange(UUID id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Sale s where s.appointmentId = :appointmentId")
    Optional<Sale> findByAppointmentForChange(UUID appointmentId);

    Page<Sale> findByClientIdInOrderByCreatedAtDescIdDesc(Collection<UUID> clientIds, Pageable pageable);

    @Query("select coalesce(sum(s.total - s.paid), 0) from Sale s where s.clientId in :clientIds")
    BigDecimal sumUnpaidOf(Collection<UUID> clientIds);

    List<Sale> findByPackageIdIn(Collection<UUID> packageIds);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Sale s where s.packageId = :packageId")
    Optional<Sale> findByPackageForChange(UUID packageId);

    /** Só atendimentos. */
    @Query("""
            select new com.agendamentoestetica.sales.repository.SaleRepository$PriceTotal(
                coalesce(sum(i.price), 0), coalesce(sum(i.discount), 0))
            from Sale s join s.items i
            where s.unitId in :unitIds and s.packageId is null and s.createdAt >= :from and s.createdAt < :until""")
    PriceTotal sumPrices(Collection<UUID> unitIds, Instant from, Instant until);

    @Query("select coalesce(sum(s.total - s.paid), 0) from Sale s where s.unitId in :unitIds")
    BigDecimal sumUnpaid(Collection<UUID> unitIds);

    @Query("""
            select s from Sale s
            where s.unitId = :unitId and s.total > s.paid and s.createdAt >= :from and s.createdAt < :until
            order by s.createdAt, s.id""")
    List<Sale> findUnpaid(UUID unitId, Instant from, Instant until);
}
