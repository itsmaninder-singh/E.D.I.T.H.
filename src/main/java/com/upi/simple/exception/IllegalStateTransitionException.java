package com.upi.simple.exception;

import com.upi.simple.state.TransactionState;

public class IllegalStateTransitionException extends AppException {
    public IllegalStateTransitionException(TransactionState from, TransactionState to) {
        super("Illegal transaction state transition: " + from + " -> " + to);
    }
}
