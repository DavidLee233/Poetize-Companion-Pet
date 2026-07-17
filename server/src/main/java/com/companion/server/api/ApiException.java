package com.companion.server.api;

public class ApiException extends RuntimeException {

    public ApiException(String message) {
        super(message);
    }
}
