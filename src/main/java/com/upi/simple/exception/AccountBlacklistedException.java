package com.upi.simple.exception;

public class AccountBlacklistedException extends AppException {
    public AccountBlacklistedException() {
        super("This account has been blacklisted");
    }
}
