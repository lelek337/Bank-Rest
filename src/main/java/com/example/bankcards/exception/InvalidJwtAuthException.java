package com.example.bankcards.exception;

public class InvalidJwtAuthException extends RuntimeException {
    public InvalidJwtAuthException(String message) {
        super(message);
    }
}
