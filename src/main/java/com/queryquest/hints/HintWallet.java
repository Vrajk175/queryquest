package com.queryquest.hints;

import java.io.Serializable;

/**
 * The hints a user can still open in ONE level (spec 6.1), plus that level's no-hint streak.
 * Plain Java with no Spring, so the rules are easy to unit test.
 */
public class HintWallet implements Serializable {

    /** What a clean (no-hint, first-time) solve did to the wallet. */
    public enum CleanSolve {
        /** The streak went up by one; not at the target yet. */
        COUNTED,
        /** The streak hit the target: +1 hint, streak back to 0. */
        EARNED_HINT,
        /** The streak hit the target, but the wallet was already full: nothing extra, streak back to 0. */
        ALREADY_FULL
    }

    private int hintsLeft;
    private int noHintStreak;

    public HintWallet(int startHints) {
        this.hintsLeft = startHints;
    }

    public int getHintsLeft() {
        return hintsLeft;
    }

    public int getNoHintStreak() {
        return noHintStreak;
    }

    public boolean isEmpty() {
        return hintsLeft == 0;
    }

    /** Opening a hint step costs 1 and resets the no-hint streak of this level. */
    public void spend() {
        if (hintsLeft == 0) throw new IllegalStateException("Wallet is empty");
        hintsLeft--;
        noHintStreak = 0;
    }

    /** A first-time correct solve in this level on which no hint step was opened. */
    public CleanSolve recordCleanSolve(int max, int streakTarget) {
        noHintStreak++;
        if (noHintStreak < streakTarget) return CleanSolve.COUNTED;
        noHintStreak = 0;
        if (hintsLeft >= max) return CleanSolve.ALREADY_FULL;
        hintsLeft++;
        return CleanSolve.EARNED_HINT;
    }
}
