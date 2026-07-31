package com.upi.simple.exception;

public class DuplicateEmailException extends AppException {
    public DuplicateEmailException(String email) {
        super("An account already exists for email: " + email);
    }
}
