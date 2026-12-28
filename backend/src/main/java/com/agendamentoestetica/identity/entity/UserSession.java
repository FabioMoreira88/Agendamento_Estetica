package com.agendamentoestetica.identity.entity;

import com.agendamentoestetica.identity.enums.ClientType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.hibernate.annotations.UuidGenerator;

@Entity
public class UserSession {

    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    @Column(nullable = false)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar")
    private ClientType client;

    private String userAgent;

    @Column(nullable = false)
    private String refreshTokenHash;

    private String previousTokenHash;

    @Column(nullable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant refreshedAt;

    @Column(nullable = false)
    private Instant expiresAt;

    private Instant revokedAt;

    protected UserSession() {}

    public UserSession(UUID userId, ClientType client, String userAgent, String refreshTokenHash, Duration ttl) {
        this.userId = userId;
        this.client = client;
        this.userAgent = userAgent;
        this.refreshTokenHash = refreshTokenHash;
        this.createdAt = Instant.now();
        this.refreshedAt = createdAt;
        this.expiresAt = createdAt.plus(ttl);
    }

    public void rotate(String newTokenHash, Duration ttl) {
        previousTokenHash = refreshTokenHash;
        refreshTokenHash = newTokenHash;
        refreshedAt = Instant.now();
        expiresAt = refreshedAt.plus(ttl);
    }

    public void revoke() {
        if (revokedAt == null) {
            revokedAt = Instant.now();
        }
    }

    public boolean isUsable() {
        return revokedAt == null && expiresAt.isAfter(Instant.now());
    }

    public boolean rotatedWithin(Duration grace) {
        return refreshedAt.plus(grace).isAfter(Instant.now());
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public ClientType getClient() {
        return client;
    }

    public String getRefreshTokenHash() {
        return refreshTokenHash;
    }

    public String getPreviousTokenHash() {
        return previousTokenHash;
    }
}
