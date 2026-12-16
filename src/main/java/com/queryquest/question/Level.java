package com.queryquest.question;

import java.util.Locale;
import java.util.Optional;

/** Difficulty levels, in the order they are shown. */
public enum Level {
    BEGINNER("Beginner", "easy", "SELECT",
            "First week on the job: find the right rows, filter them and sort them."),
    EASY("Easy", "easy", "GROUP BY",
            "The finance team wants numbers: counts, totals and averages per group."),
    MEDIUM("Medium", "medium", "JOIN",
            "Connect customers, orders and restaurants with joins and subqueries."),
    HARD("Hard", "hard", "OVER()",
            "Rankings and running totals with window functions and CTEs."),
    INTERVIEW("Interview", "hard", "★",
            "The patterns interviewers ask again and again.");

    private final String label;
    private final String cssClass;
    private final String keyword;
    private final String theme;

    Level(String label, String cssClass, String keyword, String theme) {
        this.label = label;
        this.cssClass = cssClass;
        this.keyword = keyword;
        this.theme = theme;
    }

    /** Big keyword on the level panel, e.g. "GROUP BY". */
    public String getKeyword() {
        return keyword;
    }

    /** Short story theme of the level, shown on the level panel. */
    public String getTheme() {
        return theme;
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
