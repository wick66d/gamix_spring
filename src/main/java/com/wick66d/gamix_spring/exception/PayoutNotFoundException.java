package com.wick66d.gamix_spring.exception;

public class PayoutNotFoundException extends RuntimeException {
    public PayoutNotFoundException(String message) {
        super(message);
    }
}
