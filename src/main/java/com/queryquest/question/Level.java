package com.queryquest.question;

import java.util.Locale;
import java.util.Optional;

/** Difficulty levels, in the order they are shown. */
public enum Level {
    BEGINNER("Beginner", "easy"),
    EASY("Easy", "easy"),
    MEDIUM("Medium", "medium"),
    HARD("Hard", "hard"),
    INTERVIEW("Interview", "hard");

    private final String label;
    private final String cssClass;

    Level(String label, String cssClass) {
        this.label = label;
        this.cssClass = cssClass;
    }

    public String getLabel() {
        return label;
    }

    /** CSS class for the coloured difficulty pill. */
    public String getCssClass() {
        return cssClass;
    }

    /** URL-friendly name, e.g. "easy". */
    public String getParam() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Parses ?level=easy safely; unknown values are ignored. */
    public static Optional<Level> fromParam(String value) {
        if (value == null || value.isBlank()) return Optional.empty();
        try {
            return Optional.of(valueOf(value.trim().toUpperCase(Locale.ROOT)));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
