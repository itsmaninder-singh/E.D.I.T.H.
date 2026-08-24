package com.upi.simple.exception;

public class DuplicateFavoriteContactException extends AppException {
    public DuplicateFavoriteContactException(String vpa) {
        super("Already saved as a favorite: " + vpa);
    }
}
