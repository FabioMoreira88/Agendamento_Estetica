package com.agendamentoestetica.commission.repository;

import com.agendamentoestetica.commission.entity.CommissionRule;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface CommissionRuleRepository
        extends JpaRepository<CommissionRule, UUID>, JpaSpecificationExecutor<CommissionRule> {

    /** As regras que valem em uma unidade em um dia, sem olhar o profissional nem o serviço. */
    @Query("""
            select r from CommissionRule r
            where (r.unitId is null or r.unitId = :unitId)
                and (r.campaignName is null or :day between r.startsOn and r.endsOn)""")
    List<CommissionRule> findInForce(UUID unitId, LocalDate day);
}
