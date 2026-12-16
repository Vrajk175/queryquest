package com.queryquest.progress;

import com.queryquest.common.GameRules;
import com.queryquest.hints.HintWallet;
import com.queryquest.question.Level;
import java.io.Serializable;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.SessionScope;

/**
 * Everything the game remembers about one visitor, kept in the HTTP session (Module 1b, spec 6.1 rule 8).
 * Spring creates one instance per browser session; it is gone when the session ends (30 minutes idle
 * or an app restart). Module 3 replaces it with the tables hint_wallets, user_question_progress and xp_events.
 *
 * All game rules live in this class, so they can be unit tested without Spring or a database.
 * Methods are synchronized so a double click can't spend the same hint twice.
 */
@Component
@SessionScope
public class SessionProgress implements Serializable {

    private final Map<Level, HintWallet> wallets = new EnumMap<>(Level.class);
    /** Question id → number of hint steps opened (0-3). */
    private final Map<Long, Integer> hintStepsOpened = new HashMap<>();
    /** Question id → number of submits (correct or not). */
    private final Map<Long, Integer> submits = new HashMap<>();
    private final Set<Long> solved = new HashSet<>();
    private int xp;
    private Level lastLevel;

    // ---------- reading ----------

    public synchronized HintWallet wallet(Level level, GameRules rules) {
        return wallets.computeIfAbsent(level, l -> new HintWallet(rules.hintWalletMax()));
    }

    public synchronized int stepsOpened(long questionId) {
        return hintStepsOpened.getOrDefault(questionId, 0);
    }

    public synchronized boolean isSolved(long questionId) {
        return solved.contains(questionId);
    }

    /** Status icon on the Practice list: solved, attempted (submitted but not solved) or not started. */
    public synchronized String status(long questionId) {
        if (solved.contains(questionId)) return "solved";
        if (submits.containsKey(questionId)) return "attempted";
        return "not-started";
    }

    public synchronized int getXp() {
        return xp;
    }

    /** The level of the question or level filter the user looked at last (top bar context). */
    public synchronized Level getLastLevel() {
        return lastLevel;
    }

    public synchronized void setLastLevel(Level level) {
        this.lastLevel = level;
    }

    // ---------- hints ----------

    public enum HintRefusal { ALL_SHOWN, WALLET_EMPTY }

    /**
     * Opens the next hint step of a question (steps open in order) and charges 1 from that level's wallet.
     *
     * @return the step number just opened (1-based)
     * @throws HintRefusedException if all steps are open or the wallet is empty
     */
    public synchronized int openNextHint(long questionId, Level level, int totalSteps, GameRules rules) {
        int opened = stepsOpened(questionId);
        if (opened >= totalSteps) throw new HintRefusedException(HintRefusal.ALL_SHOWN);
        HintWallet wallet = wallet(level, rules);
        if (wallet.isEmpty()) throw new HintRefusedException(HintRefusal.WALLET_EMPTY);
        wallet.spend();
        hintStepsOpened.put(questionId, opened + 1);
        lastLevel = level;
        return opened + 1;
    }

    public static class HintRefusedException extends RuntimeException {
        private final HintRefusal reason;

        HintRefusedException(HintRefusal reason) {
            super(reason.name());
            this.reason = reason;
        }

        public HintRefusal getReason() {
            return reason;
        }
    }

    // ---------- submits ----------

    /** What a submit changed: XP gained and what happened to the hint wallet. */
    public enum WalletEffect {
        /** Wrong answer: nothing changes (wrong answers don't reset the streak). */
        NONE,
        /** Correct, but the question was solved before: doesn't count. */
        ALREADY_SOLVED,
        /** First solve, but a hint was opened on this question: the streak was reset when the hint was opened. */
        USED_HINT,
        /** First clean solve; streak +1. */
        COUNTED,
        /** First clean solve that completed the streak: +1 hint. */
        EARNED_HINT,
        /** First clean solve that completed the streak, but the wallet was full. */
        ALREADY_FULL
    }

    public record SubmitEffect(int xpGained, boolean firstSolve, WalletEffect walletEffect) {
    }

    /** Records a Submit (not a Run) and applies the XP and hint-wallet rules. */
    public synchronized SubmitEffect recordSubmit(long questionId, Level level, boolean correct, GameRules rules) {
        int earlierSubmits = submits.merge(questionId, 1, Integer::sum) - 1;
        lastLevel = level;
        if (!correct) return new SubmitEffect(0, false, WalletEffect.NONE);
        if (!solved.add(questionId)) return new SubmitEffect(0, false, WalletEffect.ALREADY_SOLVED);

        boolean usedHint = stepsOpened(questionId) > 0;
        int gained = rules.xpFor(level)
                + (usedHint ? 0 : rules.xpNoHintBonus())
                + (earlierSubmits == 0 ? rules.xpFirstTryBonus() : 0);
        xp += gained;

        WalletEffect effect;
        if (usedHint) {
            effect = WalletEffect.USED_HINT;
        } else {
            effect = switch (wallet(level, rules).recordCleanSolve(rules.hintWalletMax(), rules.hintRegainStreak())) {
                case COUNTED -> WalletEffect.COUNTED;
                case EARNED_HINT -> WalletEffect.EARNED_HINT;
                case ALREADY_FULL -> WalletEffect.ALREADY_FULL;
            };
        }
        return new SubmitEffect(gained, true, effect);
    }
}
