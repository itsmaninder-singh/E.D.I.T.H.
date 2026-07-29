package com.upi.domain.exception;

public class WalletFrozenException extends DomainException {
    public WalletFrozenException(String walletId) {
        super("Wallet is frozen and cannot transact: " + walletId);
    }
}
