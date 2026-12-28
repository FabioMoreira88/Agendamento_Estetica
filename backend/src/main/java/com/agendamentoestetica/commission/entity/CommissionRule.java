package com.agendamentoestetica.commission.entity;

import com.agendamentoestetica.catalog.enums.CommissionType;
import com.agendamentoestetica.commission.enums.CommissionSource;
import com.agendamentoestetica.shared.entity.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/** Regra de comissão. A quem ela se aplica não muda depois de criada. */
@Entity
public class CommissionRule extends BaseEntity {

    @Column(updatable = false)
    private UUID unitId;

    private String campaignName;

    private LocalDate startsOn;

    private LocalDate endsOn;

    @Column(updatable = false)
    private UUID professionalId;

    @Column(updatable = false)
    private UUID serviceId;

    @Column(updatable = false)
    private UUID categoryId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar")
    private CommissionType type;

    @Column(nullable = false)
    private BigDecimal value;

    protected CommissionRule() {}

    public CommissionRule(UUID unitId, UUID professionalId, UUID serviceId, UUID categoryId) {
        this.unitId = unitId;
        this.professionalId = professionalId;
        this.serviceId = serviceId;
        this.categoryId = categoryId;
    }

    public void setRate(CommissionType type, BigDecimal value) {
        this.type = type;
        this.value = value;
    }

    public void setCampaign(String name, LocalDate startsOn, LocalDate endsOn) {
        campaignName = name;
        this.startsOn = startsOn;
        this.endsOn = endsOn;
    }

    public boolean isCampaign() {
        return campaignName != null;
    }

    public CommissionSource getSource() {
        if (isCampaign()) {
            return CommissionSource.CAMPAIGN;
        }
        if (professionalId == null) {
            return CommissionSource.CATEGORY;
        }
        return serviceId == null ? CommissionSource.PROFESSIONAL : CommissionSource.PROFESSIONAL_SERVICE;
    }

    public UUID getUnitId() {
        return unitId;
    }

    public String getCampaignName() {
        return campaignName;
    }

    public LocalDate getStartsOn() {
        return startsOn;
    }

    public LocalDate getEndsOn() {
        return endsOn;
    }

    public UUID getProfessionalId() {
        return professionalId;
    }

    public UUID getServiceId() {
        return serviceId;
    }

    public UUID getCategoryId() {
        return categoryId;
    }

    public CommissionType getType() {
        return type;
    }

    public BigDecimal getValue() {
        return value;
    }
}
