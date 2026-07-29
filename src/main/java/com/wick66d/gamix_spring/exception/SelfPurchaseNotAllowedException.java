package com.wick66d.gamix_spring.exception;

public class SelfPurchaseNotAllowedException extends RuntimeException {
    public SelfPurchaseNotAllowedException(String message) {
        super(message);
    }
}
