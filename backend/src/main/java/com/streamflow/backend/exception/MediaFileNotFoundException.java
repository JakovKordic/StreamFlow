package com.streamflow.backend.exception;

public class MediaFileNotFoundException extends RuntimeException {

    public MediaFileNotFoundException(String message) {
        super(message);
    }
}