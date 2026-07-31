package com.upi.simple.entity;

import com.upi.simple.exception.InsufficientBalanceException;
import com.upi.simple.exception.LimitExceededException;
import com.upi.simple.exception.WalletFrozenException;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "wallets")
public class Wallet {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "user_id", nullable = false, unique = true)
    private UUID userId;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal balance = BigDecimal.ZERO;

    @Column(name = "daily_limit", nullable = false, precision = 19, scale = 2)
    private BigDecimal dailyLimit;

    @Column(name = "spent_today", nullable = false, precision = 19, scale = 2)
    private BigDecimal spentToday = BigDecimal.ZERO;

    @Column(name = "spent_today_date", nullable = false)
    private LocalDate spentTodayDate = LocalDate.now();

    @Column(nullable = false)
    private String status = "ACTIVE";

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Version
    private Long version;

    public void debit(BigDecimal amount) {
        requireActive();
        if (amount.signum() <= 0) {
            throw new IllegalArgumentException("Debit amount must be positive");
        }
        if (balance.compareTo(amount) < 0) {
            throw new InsufficientBalanceException(id.toString());
        }
        rolloverIfNewDay();
        BigDecimal projected = spentToday.add(amount);
        if (projected.compareTo(dailyLimit) > 0) {
            throw new LimitExceededException(id.toString());
        }
        this.balance = balance.subtract(amount);
        this.spentToday = projected;
    }

    public void credit(BigDecimal amount) {
        requireActive();
        if (amount.signum() <= 0) {
            throw new IllegalArgumentException("Credit amount must be positive");
        }
        this.balance = balance.add(amount);
    }

    public void freeze() { this.status = "FROZEN"; }
    public void unfreeze() { this.status = "ACTIVE"; }

    private void requireActive() {
        if (!"ACTIVE".equals(status)) {
            throw new WalletFrozenException(id.toString());
        }
    }

    private void rolloverIfNewDay() {
        LocalDate today = LocalDate.now();
        if (!today.equals(spentTodayDate)) {
            this.spentToday = BigDecimal.ZERO;
            this.spentTodayDate = today;
        }
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getUserId() { return userId; }
    public void setUserId(UUID userId) { this.userId = userId; }
    public BigDecimal getBalance() { return balance; }
    public void setBalance(BigDecimal balance) { this.balance = balance; }
    public BigDecimal getDailyLimit() { return dailyLimit; }
    public void setDailyLimit(BigDecimal dailyLimit) { this.dailyLimit = dailyLimit; }
    public BigDecimal getSpentToday() { return spentToday; }
    public LocalDate getSpentTodayDate() { return spentTodayDate; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public Long getVersion() { return version; }
}
