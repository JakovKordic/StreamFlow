package com.streamflow.backend.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler =
            new GlobalExceptionHandler();

    @Test
    void shouldReturnNotFoundWhenMediaFileDoesNotExist() {
        MediaFileNotFoundException exception =
                new MediaFileNotFoundException("Media file not found");

        var response = handler.handleMediaFileNotFound(exception);

        assertEquals(
                HttpStatus.NOT_FOUND.value(),
                response.getStatusCode().value()
        );

        assertEquals(
                "Media file not found",
                response.getBody().get("error")
        );
    }

    @Test
    void shouldReturnConflictWhenMediaStateIsInvalid() {
        IllegalStateException exception =
                new IllegalStateException("Invalid media state");

        var response = handler.handleIllegalState(exception);

        assertEquals(
                HttpStatus.CONFLICT.value(),
                response.getStatusCode().value()
        );

        assertEquals(
                "Invalid media state",
                response.getBody().get("error")
        );
    }

    @Test
    void shouldReturnBadRequestWhenArgumentIsInvalid() {
        IllegalArgumentException exception =
                new IllegalArgumentException("Invalid argument");

        var response = handler.handleIllegalArgument(exception);

        assertEquals(
                HttpStatus.BAD_REQUEST.value(),
                response.getStatusCode().value()
        );

        assertEquals(
                "Invalid argument",
                response.getBody().get("error")
        );
    }

    @Test
    void shouldReturnNotFoundWhenStoredFileDoesNotExist() {
        StoredFileNotFoundException exception =
                new StoredFileNotFoundException("Stored file not found");

        var response = handler.handleStoredFileNotFound(exception);

        assertEquals(
                HttpStatus.NOT_FOUND.value(),
                response.getStatusCode().value()
        );

        assertEquals(
                "Stored file not found",
                response.getBody().get("error")
        );
    }
}