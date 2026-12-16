package com.queryquest.sandbox;

/** Whether the user's result matched the expected result, and a message explaining why not. */
public record ComparisonResult(boolean correct, String message) {

    public static ComparisonResult match() {
        return new ComparisonResult(true, "Your output matches the expected result.");
    }

    public static ComparisonResult mismatch(String message) {
        return new ComparisonResult(false, message);
    }
}
