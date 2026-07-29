package com.upi.domain.user;

import java.time.Instant;
import java.util.UUID;

public class User {

    private final UUID id;
    private final String email;
    private String passwordHash;
    private UserStatus status;
    private final Instant createdAt;

    private User(UUID id, String email, String passwordHash, UserStatus status, Instant createdAt) {
        this.id = id;
        this.email = email;
        this.passwordHash = passwordHash;
        this.status = status;
        this.createdAt = createdAt;
    }

    public static User register(String email, String passwordHash) {
        return new User(UUID.randomUUID(), email, passwordHash, UserStatus.ACTIVE, Instant.now());
    }

    public static User reconstitute(UUID id, String email, String passwordHash,
                                    UserStatus status, Instant createdAt) {
        return new User(id, email, passwordHash, status, createdAt);
    }

    public void blacklist() {
        this.status = UserStatus.BLACKLISTED;
    }

    public UUID getId() { return id; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public UserStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}
