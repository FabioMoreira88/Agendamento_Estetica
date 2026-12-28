package com.agendamentoestetica.packages.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import java.math.BigDecimal;
import java.util.UUID;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.UuidGenerator;

/** Sessões de um serviço em um modelo, com o preço de todas elas. */
@Entity
@Immutable
public class TemplateItem {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    private int position;

    @Column(nullable = false)
    private UUID serviceId;

    private int sessions;

    @Column(nullable = false)
    private BigDecimal price;

    protected TemplateItem() {}

    public TemplateItem(int position, UUID serviceId, int sessions, BigDecimal price) {
        this.position = position;
        this.serviceId = serviceId;
        this.sessions = sessions;
        this.price = price;
    }

    public UUID getId() {
        return id;
    }

    public int getPosition() {
        return position;
    }

    public UUID getServiceId() {
        return serviceId;
    }

    public int getSessions() {
        return sessions;
    }

    public BigDecimal getPrice() {
        return price;
    }
}
