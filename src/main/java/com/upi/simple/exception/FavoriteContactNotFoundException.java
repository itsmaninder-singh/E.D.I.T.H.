package com.upi.simple.exception;

public class FavoriteContactNotFoundException extends AppException {
    public FavoriteContactNotFoundException(String id) {
        super("Favorite contact not found: " + id);
    }
}
