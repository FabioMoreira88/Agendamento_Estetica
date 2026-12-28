package com.agendamentoestetica.packages.repository;

import com.agendamentoestetica.packages.entity.PackageSession;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface PackageSessionRepository extends JpaRepository<PackageSession, UUID> {

    List<PackageSession> findByPackageIdOrderByCreatedAtAscIdAsc(UUID packageId);

    List<PackageSession> findByAppointmentIdOrderByIdAsc(UUID appointmentId);

    @Query("select distinct s.packageId from PackageSession s where s.appointmentId = :appointmentId")
    List<UUID> findPackageIds(UUID appointmentId);

    @Query("""
            select coalesce(sum(s.value), 0) from PackageSession s
            where s.unitId in :unitIds and s.usedOn between :from and :to""")
    BigDecimal sumUsed(Collection<UUID> unitIds, LocalDate from, LocalDate to);
}
