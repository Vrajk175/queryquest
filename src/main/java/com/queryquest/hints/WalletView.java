package com.queryquest.hints;

import com.queryquest.common.GameRules;
import com.queryquest.question.Level;

/**
 * Wallet state as the browser sees it (top bar bulbs, hint button, level panel).
 *
 * @param level        URL name, e.g. "easy"
 * @param levelLabel   display name, e.g. "Easy"
 * @param solvesToEarn clean first-time solves still needed for the next hint
 */
public record WalletView(String level, String levelLabel, int hintsLeft, int max,
                         int noHintStreak, int streakTarget, int solvesToEarn) {

    public static WalletView of(Level level, HintWallet wallet, GameRules rules) {
        return new WalletView(level.getParam(), level.getLabel(), wallet.getHintsLeft(), rules.hintWalletMax(),
                wallet.getNoHintStreak(), rules.hintRegainStreak(),
                rules.hintRegainStreak() - wallet.getNoHintStreak());
    }

    public boolean isFull() {
        return hintsLeft >= max;
    }

    /** "Easy: 2 of 3 hints left" — the top bar tooltip. */
    public String tooltip() {
        return levelLabel + ": " + hintsLeft + " of " + max + " hint" + (max == 1 ? "" : "s") + " left";
    }

    /** One line about earning hints back, for the level panel. */
    public String earnMessage() {
        if (isFull()) return "Your " + levelLabel + " hints are full.";
        return "Solve " + solvesToEarn + " more in a row without hints to earn one back.";
    }
}
