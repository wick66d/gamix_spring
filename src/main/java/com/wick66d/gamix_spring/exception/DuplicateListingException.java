package com.wick66d.gamix_spring.exception;

public class DuplicateListingException extends RuntimeException {
    public DuplicateListingException(String message) {
        super(message);
    }

    public DuplicateListingException(String message, Throwable throwable) {
        super(message, throwable);
    }
}
