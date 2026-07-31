package com.upi.simple.exception;

public class WalletFrozenException extends AppException {
    public WalletFrozenException(String walletId) {
        super("Wallet is frozen: " + walletId);
    }
}
