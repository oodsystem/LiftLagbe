package com.liftlagbe.sharing.exception;

import org.springframework.http.HttpStatus;

public class SharingException extends RuntimeException {
    private final HttpStatus status;

    public SharingException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
