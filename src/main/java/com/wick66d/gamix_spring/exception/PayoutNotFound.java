package com.wick66d.gamix_spring.exception;

public class PayoutNotFound extends RuntimeException {
    public PayoutNotFound(String message) {
        super(message);
    }
}
