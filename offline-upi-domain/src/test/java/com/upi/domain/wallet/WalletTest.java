package com.upi.domain.wallet;

import com.upi.domain.common.Money;
import com.upi.domain.exception.InsufficientBalanceException;
import com.upi.domain.exception.LimitExceededException;
import com.upi.domain.exception.WalletFrozenException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class WalletTest {

    @Test
    void newWalletStartsAtZeroBalanceAndActive() {
        Wallet wallet = Wallet.openFor(UUID.randomUUID(), Money.of(new BigDecimal("2000.00")));

        assertEquals(Money.zero(), wallet.getBalance());
        assertEquals(WalletStatus.ACTIVE, wallet.getStatus());
    }

    @Test
    void creditIncreasesBalance() {
        Wallet wallet = Wallet.openFor(UUID.randomUUID(), Money.of(new BigDecimal("2000.00")));

        wallet.credit(Money.of(new BigDecimal("100.00")));

        assertEquals(Money.of(new BigDecimal("100.00")), wallet.getBalance());
    }

    @Test
    void debitReducesBalanceWhenSufficientFunds() {
        Wallet wallet = Wallet.openFor(UUID.randomUUID(), Money.of(new BigDecimal("2000.00")));
        wallet.credit(Money.of(new BigDecimal("500.00")));

        wallet.debit(Money.of(new BigDecimal("200.00")));

        assertEquals(Money.of(new BigDecimal("300.00")), wallet.getBalance());
    }

    @Test
    void debitBeyondBalanceThrowsInsufficientBalance() {
        Wallet wallet = Wallet.openFor(UUID.randomUUID(), Money.of(new BigDecimal("2000.00")));
        wallet.credit(Money.of(new BigDecimal("50.00")));

        assertThrows(InsufficientBalanceException.class,
                () -> wallet.debit(Money.of(new BigDecimal("100.00"))));
    }

    @Test
    void debitBeyondDailyLimitThrowsLimitExceeded() {
        Wallet wallet = Wallet.openFor(UUID.randomUUID(), Money.of(new BigDecimal("500.00")));
        wallet.credit(Money.of(new BigDecimal("10000.00")));

        assertThrows(LimitExceededException.class,
                () -> wallet.debit(Money.of(new BigDecimal("600.00"))));
    }

    @Test
    void frozenWalletRejectsDebit() {
        Wallet wallet = Wallet.openFor(UUID.randomUUID(), Money.of(new BigDecimal("2000.00")));
        wallet.credit(Money.of(new BigDecimal("500.00")));
        wallet.freeze();

        assertThrows(WalletFrozenException.class,
                () -> wallet.debit(Money.of(new BigDecimal("100.00"))));
    }

    @Test
    void frozenWalletRejectsCredit() {
        Wallet wallet = Wallet.openFor(UUID.randomUUID(), Money.of(new BigDecimal("2000.00")));
        wallet.freeze();

        assertThrows(WalletFrozenException.class,
                () -> wallet.credit(Money.of(new BigDecimal("100.00"))));
    }

    @Test
    void unfreezeRestoresNormalOperation() {
        Wallet wallet = Wallet.openFor(UUID.randomUUID(), Money.of(new BigDecimal("2000.00")));
        wallet.freeze();
        wallet.unfreeze();

        wallet.credit(Money.of(new BigDecimal("100.00")));

        assertEquals(Money.of(new BigDecimal("100.00")), wallet.getBalance());
    }

    @Test
    void negativeOrZeroDebitAmountIsRejected() {
        Wallet wallet = Wallet.openFor(UUID.randomUUID(), Money.of(new BigDecimal("2000.00")));

        assertThrows(IllegalArgumentException.class,
                () -> wallet.debit(Money.of(BigDecimal.ZERO)));
    }
}
