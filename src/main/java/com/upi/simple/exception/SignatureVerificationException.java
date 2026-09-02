package com.upi.simple.exception;

public class SignatureVerificationException extends AppException {
    public SignatureVerificationException(String reason) {
        super("Signature verification failed: " + reason);
    }
}
