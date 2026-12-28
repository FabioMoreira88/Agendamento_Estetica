package com.agendamentoestetica.push.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.util.UUID;

/** Celular em que a pessoa ativou os avisos. É um por sessão, para que sair da conta baste para parar de receber. */
@Entity
public class PushDevice {

    @Id
    private UUID sessionId;

    @Column(nullable = false, updatable = false)
    private UUID userId;

    @Column(nullable = false, updatable = false)
    private String token;

    protected PushDevice() {}

    public UUID getSessionId() {
        return sessionId;
    }

    public String getToken() {
        return token;
    }
}
