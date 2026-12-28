package com.agendamentoestetica.sales.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import java.math.BigDecimal;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;

/** Um serviço da conta, com o nome e o preço de quando ela foi aberta. */
@Entity
public class SaleItem {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    private int position;

    @Column(nullable = false)
    private UUID serviceId;

    /** Nulo na conta de um pacote, em que cada sessão pode ter um profissional. */
    private UUID professionalId;

    @Column(nullable = false)
    private String description;

    @Column(nullable = false)
    private BigDecimal price;

    @Column(nullable = false)
    private BigDecimal discount = BigDecimal.ZERO.setScale(2);

    protected SaleItem() {}

    public SaleItem(int position, UUID serviceId, UUID professionalId, String description, BigDecimal price) {
        this.position = position;
        this.serviceId = serviceId;
        this.professionalId = professionalId;
        this.description = description;
        this.price = price;
    }

    public void setDiscount(BigDecimal discount) {
        this.discount = discount;
    }

    public BigDecimal getTotal() {
        return price.subtract(discount);
    }

    public UUID getId() {
        return id;
    }

    public UUID getServiceId() {
        return serviceId;
    }

    public UUID getProfessionalId() {
        return professionalId;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public BigDecimal getDiscount() {
        return discount;
    }
}
