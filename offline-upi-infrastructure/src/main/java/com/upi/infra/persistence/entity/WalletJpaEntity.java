package com.upi.infra.persistence.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "wallets", indexes = {
        @Index(name = "idx_wallets_user_id", columnList = "user_id", unique = true)
})
public class WalletJpaEntity {

    @Id
    private UUID id;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal balance;

    @Column(name = "daily_limit", nullable = false, precision = 19, scale = 2)
    private BigDecimal dailyLimit;

    @Column(name = "spent_today", nullable = false, precision = 19, scale = 2)
    private BigDecimal spentToday;

    @Column(name = "spent_today_date", nullable = false)
    private LocalDate spentTodayDate;

    @Column(nullable = false)
    private String status;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Version
    private Long version;

    protected WalletJpaEntity() {}

    public WalletJpaEntity(UUID id, UUID userId, BigDecimal balance, BigDecimal dailyLimit,
                           BigDecimal spentToday, LocalDate spentTodayDate, String status,
                           Instant createdAt, Long version) {
        this.id = id;
        this.userId = userId;
        this.balance = balance;
        this.dailyLimit = dailyLimit;
        this.spentToday = spentToday;
        this.spentTodayDate = spentTodayDate;
        this.status = status;
        this.createdAt = createdAt;
        this.version = version;
    }

    public UUID getId() { return id; }
    public UUID getUserId() { return userId; }
    public BigDecimal getBalance() { return balance; }
    public BigDecimal getDailyLimit() { return dailyLimit; }
    public BigDecimal getSpentToday() { return spentToday; }
    public LocalDate getSpentTodayDate() { return spentTodayDate; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Long getVersion() { return version; }
}
