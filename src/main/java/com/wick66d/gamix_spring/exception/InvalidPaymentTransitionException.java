package com.wick66d.gamix_spring.exception;

public class InvalidPaymentTransitionException extends RuntimeException {
    public InvalidPaymentTransitionException(String message) {
        super(message);
    }
}
