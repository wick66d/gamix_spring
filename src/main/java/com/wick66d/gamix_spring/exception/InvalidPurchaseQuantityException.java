package com.wick66d.gamix_spring.exception;

public class InvalidPurchaseQuantityException extends RuntimeException {
    public InvalidPurchaseQuantityException(String message) {
        super(message);
    }
}
