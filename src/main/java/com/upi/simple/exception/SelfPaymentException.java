package com.upi.simple.exception;

public class SelfPaymentException extends AppException {
    public SelfPaymentException() {
        super("Cannot send a payment to yourself");
    }
}
