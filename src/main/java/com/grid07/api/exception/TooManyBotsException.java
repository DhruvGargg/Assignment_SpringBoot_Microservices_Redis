package com.grid07.api.exception;

public class TooManyBotsException extends RuntimeException {
    public TooManyBotsException(String message) {
        super(message);
    }
}
