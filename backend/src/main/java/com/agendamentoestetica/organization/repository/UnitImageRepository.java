package com.agendamentoestetica.organization.repository;

import com.agendamentoestetica.organization.dto.UnitImageDtos;
import com.agendamentoestetica.organization.entity.UnitImage;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface UnitImageRepository extends JpaRepository<UnitImage, UUID> {

    /** Sem o conteúdo, que cada navegador busca uma vez. */
    @Query("""
            select new com.agendamentoestetica.organization.dto.UnitImageDtos$Response(i.id, i.unitId)
            from UnitImage i order by i.createdAt""")
    List<UnitImageDtos.Response> findSummaries();

    @Query("select i from UnitImage i where i.unitId = :unitId or (i.unitId is null and :unitId is null)")
    Optional<UnitImage> findByUnit(UUID unitId);
}
