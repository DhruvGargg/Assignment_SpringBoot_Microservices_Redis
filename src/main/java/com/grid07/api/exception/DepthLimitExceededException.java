package com.grid07.api.exception;

public class DepthLimitExceededException extends RuntimeException {
    public DepthLimitExceededException(String message) {
        super(message);
    }
}
