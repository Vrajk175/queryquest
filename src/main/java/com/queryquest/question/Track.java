package com.queryquest.question;

/** Interview track. Only used for INTERVIEW level questions. */
public enum Track {
    DEVELOPER("Software developer"),
    DATA("SQL / data engineer");

    private final String label;

    Track(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
