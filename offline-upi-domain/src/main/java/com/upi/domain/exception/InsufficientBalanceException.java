package com.upi.domain.exception;

public class InsufficientBalanceException extends DomainException {
    public InsufficientBalanceException(String walletId) {
        super("Insufficient balance in wallet: " + walletId);
    }
}
