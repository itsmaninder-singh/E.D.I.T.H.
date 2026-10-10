package com.upi.simple.state;

import com.upi.simple.entity.Transaction;
import com.upi.simple.exception.IllegalStateTransitionException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TransactionStateMachineTest {

    private TransactionStateMachine stateMachine;
    private Transaction transaction;

    @BeforeEach
    void setUp() {
        stateMachine = new TransactionStateMachine();
        transaction = new Transaction();
        transaction.setStatus(TransactionState.CREATED);
    }

    @Test
    void testHappyPathTransitions() {
        stateMachine.transition(transaction, TransactionState.SIGNED);
        assertEquals(TransactionState.SIGNED, transaction.getStatus());

        stateMachine.transition(transaction, TransactionState.ENCRYPTED);
        assertEquals(TransactionState.ENCRYPTED, transaction.getStatus());

        stateMachine.transition(transaction, TransactionState.RELAYED);
        assertEquals(TransactionState.RELAYED, transaction.getStatus());

        stateMachine.transition(transaction, TransactionState.RECEIVED);
        assertEquals(TransactionState.RECEIVED, transaction.getStatus());

        stateMachine.transition(transaction, TransactionState.VERIFIED);
        assertEquals(TransactionState.VERIFIED, transaction.getStatus());

        stateMachine.transition(transaction, TransactionState.SETTLING);
        assertEquals(TransactionState.SETTLING, transaction.getStatus());

        stateMachine.transition(transaction, TransactionState.SUCCESS);
        assertEquals(TransactionState.SUCCESS, transaction.getStatus());

        stateMachine.transition(transaction, TransactionState.REVERSED);
        assertEquals(TransactionState.REVERSED, transaction.getStatus());
    }

    @Test
    void testSettlingToFailedTransition() {
        transaction.setStatus(TransactionState.SETTLING);
        stateMachine.transition(transaction, TransactionState.FAILED);
        assertEquals(TransactionState.FAILED, transaction.getStatus());
        assertTrue(stateMachine.isTerminal(transaction.getStatus()));
    }

    @Test
    void testInvalidTransitionThrowsException() {
        // Direct transition from CREATED to SUCCESS is prohibited
        assertThrows(IllegalStateTransitionException.class, () ->
                stateMachine.transition(transaction, TransactionState.SUCCESS));
    }

    @Test
    void testTerminalStateCannotTransition() {
        transaction.setStatus(TransactionState.FAILED);
        assertThrows(IllegalStateTransitionException.class, () ->
                stateMachine.transition(transaction, TransactionState.SUCCESS));
    }
}
