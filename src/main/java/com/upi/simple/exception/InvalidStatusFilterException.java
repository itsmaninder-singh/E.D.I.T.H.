package com.upi.simple.exception;

public class InvalidStatusFilterException extends AppException {
    public InvalidStatusFilterException(String status) {
        super("Not a valid transaction status: " + status);
    }
}
