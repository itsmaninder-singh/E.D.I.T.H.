package com.upi.simple.entity;

import com.upi.simple.exception.InsufficientBalanceException;
import com.upi.simple.exception.LimitExceededException;
import com.upi.simple.exception.WalletFrozenException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class WalletTest {

    private Wallet wallet;

    @BeforeEach
    void setUp() {
        wallet = new Wallet();
        wallet.setId(UUID.randomUUID());
        wallet.setUserId(UUID.randomUUID());
        wallet.setBalance(new BigDecimal("1000.00"));
        wallet.setOpeningBalance(new BigDecimal("1000.00"));
        wallet.setDailyLimit(new BigDecimal("500.00"));
    }

    @Test
    void testDebitSuccess() {
        wallet.debit(new BigDecimal("200.00"));
        assertEquals(new BigDecimal("800.00"), wallet.getBalance());
        assertEquals(new BigDecimal("200.00"), wallet.getSpentToday());
    }

    @Test
    void testCreditSuccess() {
        wallet.credit(new BigDecimal("300.00"));
        assertEquals(new BigDecimal("1300.00"), wallet.getBalance());
    }

    @Test
    void testDebitInsufficientBalanceThrows() {
        assertThrows(InsufficientBalanceException.class, () ->
                wallet.debit(new BigDecimal("1500.00")));
    }

    @Test
    void testDebitLimitExceededThrows() {
        assertThrows(LimitExceededException.class, () ->
                wallet.debit(new BigDecimal("600.00")));
    }

    @Test
    void testFrozenWalletThrowsOnDebitAndCredit() {
        wallet.freeze();
        assertEquals("FROZEN", wallet.getStatus());

        assertThrows(WalletFrozenException.class, () ->
                wallet.debit(new BigDecimal("10.00")));

        assertThrows(WalletFrozenException.class, () ->
                wallet.credit(new BigDecimal("10.00")));

        wallet.unfreeze();
        assertEquals("ACTIVE", wallet.getStatus());
        wallet.debit(new BigDecimal("10.00"));
        assertEquals(new BigDecimal("990.00"), wallet.getBalance());
    }

    @Test
    void testNegativeOrZeroAmountThrows() {
        assertThrows(IllegalArgumentException.class, () ->
                wallet.debit(BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class, () ->
                wallet.debit(new BigDecimal("-10.00")));
        assertThrows(IllegalArgumentException.class, () ->
                wallet.credit(BigDecimal.ZERO));
        assertThrows(IllegalArgumentException.class, () ->
                wallet.credit(new BigDecimal("-10.00")));
    }

    @Test
    void testOfflineQuotaConsumeSuccessAndLimitExceeded() {
        wallet.setOfflineQuota(new BigDecimal("300.00"));
        assertEquals(BigDecimal.ZERO, wallet.getOfflineSpent());

        wallet.consumeOfflineQuota(new BigDecimal("100.00"));
        assertEquals(new BigDecimal("100.00"), wallet.getOfflineSpent());

        wallet.consumeOfflineQuota(new BigDecimal("200.00"));
        assertEquals(new BigDecimal("300.00"), wallet.getOfflineSpent());

        assertThrows(LimitExceededException.class, () ->
                wallet.consumeOfflineQuota(new BigDecimal("50.00")));

        wallet.resetOfflineSpent();
        assertEquals(BigDecimal.ZERO, wallet.getOfflineSpent());
    }

    @Test
    void testOfflineQuotaRollbackAndReplenish() {
        wallet.setOfflineQuota(new BigDecimal("500.00"));
        wallet.consumeOfflineQuota(new BigDecimal("200.00"));
        assertEquals(new BigDecimal("200.00"), wallet.getOfflineSpent());

        wallet.rollbackOfflineQuota(new BigDecimal("100.00"));
        assertEquals(new BigDecimal("100.00"), wallet.getOfflineSpent());

        wallet.replenishOfflineQuota(new BigDecimal("300.00"));
        assertEquals(new BigDecimal("800.00"), wallet.getOfflineQuota());
        assertEquals(BigDecimal.ZERO, wallet.getOfflineSpent());
    }
}
