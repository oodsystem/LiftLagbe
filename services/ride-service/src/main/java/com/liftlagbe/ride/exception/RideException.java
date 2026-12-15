package com.liftlagbe.ride.exception;

import org.springframework.http.HttpStatus;

public class RideException extends RuntimeException {
    private final HttpStatus status;

    public RideException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
