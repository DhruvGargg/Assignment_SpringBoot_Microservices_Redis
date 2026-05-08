package com.grid07.api.controller;

import com.grid07.api.exception.CooldownActiveException;
import com.grid07.api.exception.DepthLimitExceededException;
import com.grid07.api.exception.TooManyBotsException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(TooManyBotsException.class)
    public ResponseEntity<String> handleTooManyBotsException(TooManyBotsException ex) {
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(ex.getMessage());
    }

    @ExceptionHandler(DepthLimitExceededException.class)
    public ResponseEntity<String> handleDepthLimitExceededException(DepthLimitExceededException ex) {
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(ex.getMessage());
    }

    @ExceptionHandler(CooldownActiveException.class)
    public ResponseEntity<String> handleCooldownActiveException(CooldownActiveException ex) {
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(ex.getMessage());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<String> handleGenericException(Exception ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("An unexpected error occurred: " + ex.getMessage());
    }
}
