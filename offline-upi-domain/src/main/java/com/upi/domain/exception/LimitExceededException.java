package com.upi.domain.exception;

public class LimitExceededException extends DomainException {
    public LimitExceededException(String walletId, String limitType) {
        super("Wallet " + walletId + " exceeded its " + limitType + " limit");
    }
}
