package com.upi.simple.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "reconciliation_issues")
public class ReconciliationIssue {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "wallet_id", nullable = false)
    private UUID walletId;

    @Column(name = "expected_balance", nullable = false, precision = 19, scale = 2)
    private BigDecimal expectedBalance;

    @Column(name = "actual_balance", nullable = false, precision = 19, scale = 2)
    private BigDecimal actualBalance;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal discrepancy;

    @Column(nullable = false)
    private boolean resolved = false;

    @Column(name = "detected_at", nullable = false)
    private Instant detectedAt = Instant.now();

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getWalletId() { return walletId; }
    public void setWalletId(UUID walletId) { this.walletId = walletId; }
    public BigDecimal getExpectedBalance() { return expectedBalance; }
    public void setExpectedBalance(BigDecimal expectedBalance) { this.expectedBalance = expectedBalance; }
    public BigDecimal getActualBalance() { return actualBalance; }
    public void setActualBalance(BigDecimal actualBalance) { this.actualBalance = actualBalance; }
    public BigDecimal getDiscrepancy() { return discrepancy; }
    public void setDiscrepancy(BigDecimal discrepancy) { this.discrepancy = discrepancy; }
    public boolean isResolved() { return resolved; }
    public void setResolved(boolean resolved) { this.resolved = resolved; }
    public Instant getDetectedAt() { return detectedAt; }
}