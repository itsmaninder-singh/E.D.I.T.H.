package com.upi.simple.exception;

public class InvalidTransactionStateException extends AppException {
    public InvalidTransactionStateException(String transactionId, String currentStatus, String attemptedAction) {
        super("Transaction " + transactionId + " is " + currentStatus + " — cannot " + attemptedAction);
    }
}
