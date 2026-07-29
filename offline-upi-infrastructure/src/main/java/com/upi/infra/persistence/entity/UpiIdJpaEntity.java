package com.upi.infra.persistence.entity;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "upi_ids", indexes = {
        @Index(name = "idx_upi_ids_vpa", columnList = "vpa", unique = true),
        @Index(name = "idx_upi_ids_user_id", columnList = "user_id")
})
public class UpiIdJpaEntity {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(nullable = false, unique = true)
    private String vpa;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    protected UpiIdJpaEntity() {}

    public UpiIdJpaEntity(UUID id, UUID userId, String vpa, boolean active, Instant createdAt) {
        this.id = id;
        this.userId = userId;
        this.vpa = vpa;
        this.active = active;
        this.createdAt = createdAt;
    }

    public UUID getId() { return id; }
    public UUID getUserId() { return userId; }
    public String getVpa() { return vpa; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
}
