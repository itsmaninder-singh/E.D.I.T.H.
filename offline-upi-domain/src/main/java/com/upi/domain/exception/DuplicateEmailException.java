package com.upi.domain.exception;

public class DuplicateEmailException extends DomainException {
    public DuplicateEmailException(String email) {
        super("An account already exists for email: " + email);
    }
}
