package com.wick66d.gamix_spring.exception;

public class InvalidPayoutTransitionException extends RuntimeException {
    public InvalidPayoutTransitionException(String message) {
        super(message);
    }
}
