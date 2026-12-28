package com.agendamentoestetica.packages.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;

/** Sessão usada em um atendimento. O banco só aceita mudar o valor. */
@Entity
public class PackageSession {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(nullable = false, updatable = false)
    private UUID packageId;

    @Column(nullable = false, updatable = false)
    private UUID itemId;

    @Column(updatable = false)
    private int number;

    @Column(nullable = false, updatable = false)
    private UUID appointmentId;

    @Column(nullable = false, updatable = false)
    private UUID unitId;

    @Column(nullable = false, updatable = false)
    private UUID serviceId;

    @Column(nullable = false, updatable = false)
    private UUID professionalId;

    @Column(nullable = false, updatable = false)
    private LocalDate usedOn;

    @Column(nullable = false)
    private BigDecimal value;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    protected PackageSession() {}

    public PackageSession(
            ClientPackage sold,
            PackageItem item,
            UUID appointmentId,
            UUID unitId,
            UUID professionalId,
            LocalDate usedOn,
            BigDecimal itemPrice) {
        packageId = sold.getId();
        itemId = item.getId();
        number = item.use();
        serviceId = item.getServiceId();
        this.appointmentId = appointmentId;
        this.unitId = unitId;
        this.professionalId = professionalId;
        this.usedOn = usedOn;
        value = item.valueOf(number, itemPrice);
        createdAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    public void setValue(BigDecimal value) {
        this.value = value;
    }

    public UUID getId() {
        return id;
    }

    public UUID getPackageId() {
        return packageId;
    }

    public UUID getItemId() {
        return itemId;
    }

    public int getNumber() {
        return number;
    }

    public UUID getAppointmentId() {
        return appointmentId;
    }

    public UUID getUnitId() {
        return unitId;
    }

    public UUID getServiceId() {
        return serviceId;
    }

    public UUID getProfessionalId() {
        return professionalId;
    }

    public LocalDate getUsedOn() {
        return usedOn;
    }

    public BigDecimal getValue() {
        return value;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
