package com.upi.simple.exception;

public class NoSigningKeyException extends AppException {
    public NoSigningKeyException(String vpa) {
        super("No signing key registered for sender: " + vpa);
    }
}
