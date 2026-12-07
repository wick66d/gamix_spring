package com.wick66d.gamix_spring.exception;

public class PayoutNotAllowedException extends RuntimeException {
    public PayoutNotAllowedException(String message) {
        super(message);
    }
}
