package com.upi.domain.wallet;

import com.upi.domain.common.Money;
import com.upi.domain.exception.InsufficientBalanceException;
import com.upi.domain.exception.LimitExceededException;
import com.upi.domain.exception.WalletFrozenException;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public class Wallet {

    private final UUID id;
    private final UUID userId;
    private Money balance;
    private Money dailyLimit;
    private Money spentToday;
    private LocalDate spentTodayDate;
    private WalletStatus status;
    private final Instant createdAt;
    private long version;

    private Wallet(UUID id, UUID userId, Money balance, Money dailyLimit,
                   WalletStatus status, Instant createdAt, long version) {
        this.id = id;
        this.userId = userId;
        this.balance = balance;
        this.dailyLimit = dailyLimit;
        this.spentToday = Money.zero();
        this.spentTodayDate = LocalDate.now();
        this.status = status;
        this.createdAt = createdAt;
        this.version = version;
    }

    public static Wallet openFor(UUID userId, Money defaultDailyLimit) {
        return new Wallet(UUID.randomUUID(), userId, Money.zero(),
                defaultDailyLimit, WalletStatus.ACTIVE, Instant.now(), 0L);
    }

    public static Wallet reconstitute(UUID id, UUID userId, Money balance, Money dailyLimit,
                                      Money spentToday, LocalDate spentTodayDate,
                                      WalletStatus status, Instant createdAt, long version) {
        Wallet w = new Wallet(id, userId, balance, dailyLimit, status, createdAt, version);
        w.spentToday = spentToday;
        w.spentTodayDate = spentTodayDate;
        return w;
    }

    public void debit(Money amount) {
        requireActive();
        if (amount.isNegativeOrZero()) {
            throw new IllegalArgumentException("Debit amount must be positive");
        }
        if (balance.isLessThan(amount)) {
            throw new InsufficientBalanceException(id.toString());
        }
        rolloverDailySpendIfNewDay();
        Money projectedSpend = spentToday.add(amount);
        if (projectedSpend.isGreaterThan(dailyLimit)) {
            throw new LimitExceededException(id.toString(), "daily");
        }
        this.balance = balance.subtract(amount);
        this.spentToday = projectedSpend;
    }

    public void credit(Money amount) {
        requireActive();
        if (amount.isNegativeOrZero()) {
            throw new IllegalArgumentException("Credit amount must be positive");
        }
        this.balance = balance.add(amount);
    }

    public void freeze() {
        this.status = WalletStatus.FROZEN;
    }

    public void unfreeze() {
        this.status = WalletStatus.ACTIVE;
    }

    private void requireActive() {
        if (status != WalletStatus.ACTIVE) {
            throw new WalletFrozenException(id.toString());
        }
    }

    private void rolloverDailySpendIfNewDay() {
        LocalDate today = LocalDate.now();
        if (!today.equals(spentTodayDate)) {
            this.spentToday = Money.zero();
            this.spentTodayDate = today;
        }
    }

    public UUID getId() { return id; }
    public UUID getUserId() { return userId; }
    public Money getBalance() { return balance; }
    public Money getDailyLimit() { return dailyLimit; }
    public Money getSpentToday() { return spentToday; }
    public LocalDate getSpentTodayDate() { return spentTodayDate; }
    public WalletStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public long getVersion() { return version; }
}
