package com.wick66d.gamix_spring.exception;

public class DuplicateDeliveryCodeException extends RuntimeException {
    public DuplicateDeliveryCodeException(String message) {
        super(message);
    }

    public DuplicateDeliveryCodeException(String message, Throwable throwable) {
        super(message, throwable);
    }
}
