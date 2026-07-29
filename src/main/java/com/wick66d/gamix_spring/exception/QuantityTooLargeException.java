package com.wick66d.gamix_spring.exception;

public class QuantityTooLargeException extends RuntimeException {
    public QuantityTooLargeException(String message) {
        super(message);
    }
}
