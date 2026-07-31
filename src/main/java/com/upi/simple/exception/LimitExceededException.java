package com.upi.simple.exception;

public class LimitExceededException extends AppException {
    public LimitExceededException(String walletId) {
        super("Wallet " + walletId + " exceeded its daily limit");
    }
}
