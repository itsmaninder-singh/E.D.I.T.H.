package com.upi.simple.exception;

public class InsufficientBalanceException extends AppException {
    public InsufficientBalanceException(String walletId) {
        super("Insufficient balance in wallet: " + walletId);
    }
}
