package com.upi.simple.exception;

public class TransactionNotFoundException extends AppException {
    public TransactionNotFoundException(String id) {
        super("Transaction not found: " + id);
    }
}
