package com.wick66d.gamix_spring.exception;

public class InvalidOrderDetailsException extends RuntimeException {
    public InvalidOrderDetailsException(String message) {
        super(message);
    }
}
