package com.agendamentoestetica.client.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

/**
 * Cadastro que uma conta do aplicativo alcança. Uma conta pode ter dois: o criado com ela e o que a recepção já tinha.
 */
@Entity
public class ClientAccount {

    @Id
    private UUID clientId;

    @Column(nullable = false, updatable = false)
    private UUID userId;

    @Column(nullable = false)
    private boolean main;

    @Column(nullable = false, updatable = false)
    private Instant linkedAt;

    @Column(updatable = false)
    private UUID linkedBy;

    protected ClientAccount() {}

    /** @param linkedBy quem da equipe ligou, ou nulo no cadastro criado junto com a conta */
    public ClientAccount(UUID clientId, UUID userId, UUID linkedBy) {
        this.clientId = clientId;
        this.userId = userId;
        this.linkedBy = linkedBy;
        main = true;
        linkedAt = Instant.now().truncatedTo(ChronoUnit.MICROS);
    }

    public void setMain(boolean main) {
        this.main = main;
    }

    public UUID getClientId() {
        return clientId;
    }

    public UUID getUserId() {
        return userId;
    }

    public boolean isMain() {
        return main;
    }

    public Instant getLinkedAt() {
        return linkedAt;
    }

    public UUID getLinkedBy() {
        return linkedBy;
    }
}
