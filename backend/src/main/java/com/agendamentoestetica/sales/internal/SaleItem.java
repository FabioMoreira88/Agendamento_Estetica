package com.agendamentoestetica.sales.internal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import java.math.BigDecimal;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;

/** Um serviço da conta, com o nome e o preço do momento da chegada. */
@Entity
class SaleItem {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    private int position;

    @Column(nullable = false)
    private UUID serviceId;

    @Column(nullable = false)
    private UUID professionalId;

    @Column(nullable = false)
    private String description;

    @Column(nullable = false)
    private BigDecimal price;

    @Column(nullable = false)
    private BigDecimal discount = BigDecimal.ZERO.setScale(2);

    protected SaleItem() {}

    SaleItem(int position, UUID serviceId, UUID professionalId, String description, BigDecimal price) {
        this.position = position;
        this.serviceId = serviceId;
        this.professionalId = professionalId;
        this.description = description;
        this.price = price;
    }

    void setDiscount(BigDecimal discount) {
        this.discount = discount;
    }

    BigDecimal getTotal() {
        return price.subtract(discount);
    }

    UUID getId() {
        return id;
    }

    UUID getProfessionalId() {
        return professionalId;
    }

    String getDescription() {
        return description;
    }

    BigDecimal getPrice() {
        return price;
    }

    BigDecimal getDiscount() {
        return discount;
    }
}
