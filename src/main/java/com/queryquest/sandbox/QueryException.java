package com.queryquest.sandbox;

/**
 * A problem with the user's query that should be shown to the user as-is
 * (empty editor, not a SELECT, syntax error, timeout...).
 */
public class QueryException extends RuntimeException {

    public QueryException(String userMessage) {
        super(userMessage);
    }

    public QueryException(String userMessage, Throwable cause) {
        super(userMessage, cause);
    }
}
