package com.agendamentoestetica.packages.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;

/** Sessões de um serviço em um pacote vendido. */
@Entity
public class PackageItem {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(updatable = false)
    private int position;

    @Column(nullable = false, updatable = false)
    private UUID serviceId;

    @Column(nullable = false, updatable = false)
    private String description;

    @Column(updatable = false)
    private int sessions;

    private int used;

    protected PackageItem() {}

    public PackageItem(int position, UUID serviceId, String description, int sessions) {
        this.position = position;
        this.serviceId = serviceId;
        this.description = description;
        this.sessions = sessions;
    }

    /** @return o número da sessão usada, a partir de 1 */
    int use() {
        if (getRemaining() == 0) {
            throw new IllegalStateException("O pacote não tem mais sessões deste serviço");
        }
        used++;
        return used;
    }

    public int getRemaining() {
        return sessions - used;
    }

    /** As frações de centavo se acumulam, para que as sessões somem exatamente o preço. */
    public BigDecimal valueOf(int number, BigDecimal price) {
        return share(number, price).subtract(share(number - 1, price));
    }

    private BigDecimal share(int count, BigDecimal price) {
        return price.multiply(BigDecimal.valueOf(count))
                .divide(BigDecimal.valueOf(sessions), 2, RoundingMode.HALF_UP);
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

    public String getDescription() {
        return description;
    }

    public int getSessions() {
        return sessions;
    }

    public int getUsed() {
        return used;
    }
}
