package com.upi.domain.upi;

import java.time.Instant;
import java.util.UUID;

public class UpiId {

    private final UUID id;
    private final UUID userId;
    private final String vpa;
    private boolean active;
    private final Instant createdAt;

    private UpiId(UUID id, UUID userId, String vpa, boolean active, Instant createdAt) {
        this.id = id;
        this.userId = userId;
        this.vpa = vpa;
        this.active = active;
        this.createdAt = createdAt;
    }

    public static UpiId createFor(UUID userId, String vpa) {
        return new UpiId(UUID.randomUUID(), userId, vpa, true, Instant.now());
    }

    public static UpiId reconstitute(UUID id, UUID userId, String vpa, boolean active, Instant createdAt) {
        return new UpiId(id, userId, vpa, active, createdAt);
    }

    public void deactivate() { this.active = false; }

    public UUID getId() { return id; }
    public UUID getUserId() { return userId; }
    public String getVpa() { return vpa; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
}
