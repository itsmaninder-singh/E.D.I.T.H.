package com.upi.simple.exception;

public class UserNotFoundException extends AppException {
    public UserNotFoundException(String email) {
        super("No user found with email: " + email);
    }
}
