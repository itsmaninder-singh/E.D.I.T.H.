package com.upi.domain.exception;

public class UpiIdNotFoundException extends DomainException {
    public UpiIdNotFoundException(String vpa) {
        super("No account found for UPI ID: " + vpa);
    }
}
