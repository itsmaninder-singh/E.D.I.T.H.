package com.upi.domain.exception;

public class VpaAlreadyRegisteredException extends DomainException {
    public VpaAlreadyRegisteredException(String vpa) {
        super("UPI ID already registered: " + vpa);
    }
}
