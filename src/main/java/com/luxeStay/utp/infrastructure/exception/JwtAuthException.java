package com.luxeStay.utp.infrastructure.exception;

public class JwtAuthException extends RuntimeException {

    public JwtAuthException(String message) {
        super(message);
    }
}
