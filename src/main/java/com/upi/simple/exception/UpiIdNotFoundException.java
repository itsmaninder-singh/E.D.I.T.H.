package com.upi.simple.exception;

public class UpiIdNotFoundException extends AppException {
    public UpiIdNotFoundException(String vpa) {
        super("No account found for UPI ID: " + vpa);
    }
}
