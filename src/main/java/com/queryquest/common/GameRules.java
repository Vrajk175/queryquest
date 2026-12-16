package com.queryquest.common;

import com.queryquest.question.Level;
import java.util.EnumMap;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Tunable game numbers (spec sections 6.1 and 6.2), under "queryquest.game" in application.yml.
 * Keep every game number here, not hard-coded across the code.
 *
 * @param hintWalletMax    hints per level wallet: the start value and the maximum (3)
 * @param hintRegainStreak first-time solves in a row without hints that earn one hint back (3)
 * @param xpFirstSolve     XP for the first correct solve of a question, per level
 * @param xpNoHintBonus    extra XP when no hint step was opened on the question
 * @param xpFirstTryBonus  extra XP when the very first submit was correct
 */
@ConfigurationProperties("queryquest.game")
public record GameRules(
        @DefaultValue("3") int hintWalletMax,
        @DefaultValue("3") int hintRegainStreak,
        Map<Level, Integer> xpFirstSolve,
        @DefaultValue("5") int xpNoHintBonus,
        @DefaultValue("5") int xpFirstTryBonus) {

    private static final Map<Level, Integer> DEFAULT_XP = Map.of(
            Level.BEGINNER, 5, Level.EASY, 10, Level.MEDIUM, 20, Level.HARD, 30, Level.INTERVIEW, 40);

    public GameRules {
        // Fill in any level missing from the configuration with the spec's default.
        Map<Level, Integer> xp = new EnumMap<>(DEFAULT_XP);
        if (xpFirstSolve != null) xp.putAll(xpFirstSolve);
        xpFirstSolve = Map.copyOf(xp);
    }

    /** The numbers from the spec. Handy in unit tests. */
    public static GameRules defaults() {
        return new GameRules(3, 3, null, 5, 5);
    }

    public int xpFor(Level level) {
        return xpFirstSolve.get(level);
    }
}
