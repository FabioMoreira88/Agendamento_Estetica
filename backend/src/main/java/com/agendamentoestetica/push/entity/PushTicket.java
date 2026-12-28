package com.agendamentoestetica.push.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.domain.Persistable;

/** Senha que o serviço dá a cada aviso aceito, para perguntar depois se a Apple ou o Google também o aceitaram. */
@Entity
public class PushTicket implements Persistable<String> {

    @Id
    private String id;

    @Column(nullable = false, updatable = false)
    private UUID messageId;

    @Column(nullable = false, updatable = false)
    private String token;

    @Column(nullable = false, updatable = false)
    private Instant sentAt;

    protected PushTicket() {}

    public PushTicket(String id, UUID messageId, String token, Instant sentAt) {
        this.id = id;
        this.messageId = messageId;
        this.token = token;
        this.sentAt = sentAt;
    }

    @Override
    public String getId() {
        return id;
    }

    /** Uma senha nunca muda, então gravar é sempre inserir. */
    @Override
    public boolean isNew() {
        return true;
    }

    public UUID getMessageId() {
        return messageId;
    }

    public String getToken() {
        return token;
    }

    public Instant getSentAt() {
        return sentAt;
    }
}
