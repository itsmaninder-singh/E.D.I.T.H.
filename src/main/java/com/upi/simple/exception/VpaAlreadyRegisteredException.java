package com.upi.simple.exception;

public class VpaAlreadyRegisteredException extends AppException {
    public VpaAlreadyRegisteredException(String vpa) {
        super("UPI ID already registered: " + vpa);
    }
}
