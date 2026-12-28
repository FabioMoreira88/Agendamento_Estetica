package com.agendamentoestetica.packages.entity;

import com.agendamentoestetica.packages.enums.PackageStatus;
import com.agendamentoestetica.shared.entity.BaseEntity;
import com.agendamentoestetica.shared.exception.ApiException;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.BatchSize;

/** Pacote vendido a um cliente. O dinheiro fica na conta do pacote, no módulo de vendas. */
@Entity
public class ClientPackage extends BaseEntity {

    @Column(nullable = false, updatable = false)
    private UUID unitId;

    @Column(nullable = false, updatable = false)
    private UUID clientId;

    @Column(nullable = false, updatable = false)
    private UUID templateId;

    @Column(nullable = false, updatable = false)
    private UUID requestId;

    @Column(nullable = false, updatable = false)
    private String name;

    @Column(nullable = false, updatable = false)
    private LocalDate soldOn;

    @Column(nullable = false, updatable = false)
    private UUID soldBy;

    @Column(nullable = false)
    private LocalDate expiresOn;

    private Instant cancelledAt;

    private UUID cancelledBy;

    private String cancellationReason;

    @OneToMany(cascade = CascadeType.PERSIST)
    @JoinColumn(name = "package_id", nullable = false, updatable = false)
    @OrderBy("position")
    @BatchSize(size = 100)
    private List<PackageItem> items = new ArrayList<>();

    @OneToMany(cascade = CascadeType.PERSIST)
    @JoinColumn(name = "package_id", nullable = false, updatable = false)
    @OrderBy("extendedAt, id")
    @BatchSize(size = 100)
    private List<PackageExtension> extensions = new ArrayList<>();

    protected ClientPackage() {}

    public ClientPackage(
            UUID unitId,
            UUID clientId,
            PackageTemplate template,
            List<PackageItem> items,
            UUID requestId,
            LocalDate soldOn,
            UUID soldBy) {
        this.unitId = unitId;
        this.clientId = clientId;
        this.requestId = requestId;
        this.soldOn = soldOn;
        this.soldBy = soldBy;
        templateId = template.getId();
        name = template.getName();
        expiresOn = soldOn.plusDays(template.getValidityDays());
        this.items.addAll(items);
    }

    public void extend(LocalDate until, String reason, UUID actorId) {
        requireRemaining();
        if (!until.isAfter(expiresOn)) {
            throw ApiException.invalid("A nova validade precisa ser depois da atual.");
        }
        extensions.add(new PackageExtension(expiresOn, until, reason, actorId));
        expiresOn = until;
    }

    public void cancel(String reason, UUID actorId) {
        requireRemaining();
        cancelledAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
        cancelledBy = actorId;
        cancellationReason = reason;
    }

    private void requireRemaining() {
        if (cancelledAt != null) {
            throw ApiException.conflict("Este pacote já foi cancelado.");
        }
        if (getRemaining() == 0) {
            throw ApiException.conflict("Todas as sessões deste pacote já foram usadas.");
        }
    }

    public int getRemaining() {
        return items.stream().mapToInt(PackageItem::getRemaining).sum();
    }

    /** @param today o dia na unidade que vendeu */
    public PackageStatus getStatus(LocalDate today) {
        if (cancelledAt != null) {
            return PackageStatus.CANCELLED;
        }
        if (getRemaining() == 0) {
            return PackageStatus.FINISHED;
        }
        return today.isAfter(expiresOn) ? PackageStatus.EXPIRED : PackageStatus.ACTIVE;
    }

    public UUID getUnitId() {
        return unitId;
    }

    public UUID getClientId() {
        return clientId;
    }

    public UUID getTemplateId() {
        return templateId;
    }

    public UUID getRequestId() {
        return requestId;
    }

    public String getName() {
        return name;
    }

    public LocalDate getSoldOn() {
        return soldOn;
    }

    public UUID getSoldBy() {
        return soldBy;
    }

    public LocalDate getExpiresOn() {
        return expiresOn;
    }

    public Instant getCancelledAt() {
        return cancelledAt;
    }

    public UUID getCancelledBy() {
        return cancelledBy;
    }

    public String getCancellationReason() {
        return cancellationReason;
    }

    public List<PackageItem> getItems() {
        return List.copyOf(items);
    }

    public List<PackageExtension> getExtensions() {
        return List.copyOf(extensions);
    }
}
