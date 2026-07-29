package com.upi.domain.exception;

public class InvalidTransactionStateException extends DomainException {
    public InvalidTransactionStateException(String transactionId, String from, String to) {
        super("Transaction " + transactionId + " cannot move from " + from + " to " + to);
    }
}
