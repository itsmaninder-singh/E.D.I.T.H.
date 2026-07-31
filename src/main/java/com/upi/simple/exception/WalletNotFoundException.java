package com.upi.simple.exception;

public class WalletNotFoundException extends AppException {
    public WalletNotFoundException(String userId) {
        super("No wallet found for user: " + userId);
    }
}
