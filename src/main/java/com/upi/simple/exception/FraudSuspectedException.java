package com.upi.simple.exception;

public class FraudSuspectedException extends AppException {
    public FraudSuspectedException(String rules) {
        super("Transaction blocked by fraud detection (" + rules + ") — wallet has been frozen for review");
    }
}
