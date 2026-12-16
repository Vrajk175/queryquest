package com.queryquest.common;

import org.springframework.http.HttpStatus;

/** A refusal with a plain-language message, sent to the browser as {"error": "..."} with the given status. */
public class ApiException extends RuntimeException {

    private final HttpStatus status;

    public ApiException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
