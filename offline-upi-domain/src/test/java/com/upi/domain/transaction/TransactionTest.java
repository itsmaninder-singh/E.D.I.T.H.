package com.upi.domain.transaction;

import com.upi.domain.common.Money;
import com.upi.domain.exception.InvalidTransactionStateException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class TransactionTest {

    @Test
    void newTransactionStartsPending() {
        Transaction txn = Transaction.initiate("key-1", UUID.randomUUID(), UUID.randomUUID(),
                Money.of(new BigDecimal("100.00")));

        assertEquals(TransactionStatus.PENDING, txn.getStatus());
    }

    @Test
    void happyPathReachesCompleted() {
        Transaction txn = Transaction.initiate("key-2", UUID.randomUUID(), UUID.randomUUID(),
                Money.of(new BigDecimal("100.00")));

        txn.transitionTo(TransactionStatus.PROCESSING);
        txn.transitionTo(TransactionStatus.COMPLETED);

        assertEquals(TransactionStatus.COMPLETED, txn.getStatus());
        assertNotNull(txn.getSettledAt());
    }

    @Test
    void cannotJumpDirectlyFromPendingToCompleted() {
        Transaction txn = Transaction.initiate("key-3", UUID.randomUUID(), UUID.randomUUID(),
                Money.of(new BigDecimal("100.00")));

        assertThrows(InvalidTransactionStateException.class,
                () -> txn.transitionTo(TransactionStatus.COMPLETED));
    }

    @Test
    void terminalStateHasNoOutgoingTransitions() {
        Transaction txn = Transaction.initiate("key-4", UUID.randomUUID(), UUID.randomUUID(),
                Money.of(new BigDecimal("100.00")));
        txn.transitionTo(TransactionStatus.PROCESSING);
        txn.transitionTo(TransactionStatus.FAILED);

        assertThrows(InvalidTransactionStateException.class,
                () -> txn.transitionTo(TransactionStatus.PROCESSING));
    }

    @Test
    void completedTransactionCanBeReversedOrRefunded() {
        Transaction txn = Transaction.initiate("key-5", UUID.randomUUID(), UUID.randomUUID(),
                Money.of(new BigDecimal("100.00")));
        txn.transitionTo(TransactionStatus.PROCESSING);
        txn.transitionTo(TransactionStatus.COMPLETED);

        assertDoesNotThrow(() -> txn.transitionTo(TransactionStatus.REVERSED));
    }

    @Test
    void senderCannotEqualReceiver() {
        UUID sameWallet = UUID.randomUUID();
        assertThrows(IllegalArgumentException.class,
                () -> Transaction.initiate("key-6", sameWallet, sameWallet, Money.of(new BigDecimal("50.00"))));
    }

    @Test
    void amountMustBePositive() {
        assertThrows(IllegalArgumentException.class,
                () -> Transaction.initiate("key-7", UUID.randomUUID(), UUID.randomUUID(), Money.zero()));
    }

    @Test
    void markFailedSetsReasonAndTransitionsToFailed() {
        Transaction txn = Transaction.initiate("key-8", UUID.randomUUID(), UUID.randomUUID(),
                Money.of(new BigDecimal("100.00")));
        txn.transitionTo(TransactionStatus.PROCESSING);

        txn.markFailed("insufficient balance");

        assertEquals(TransactionStatus.FAILED, txn.getStatus());
        assertEquals("insufficient balance", txn.getFailureReason());
    }
}
