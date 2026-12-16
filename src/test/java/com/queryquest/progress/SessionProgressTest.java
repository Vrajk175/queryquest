package com.queryquest.progress;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.queryquest.common.GameRules;
import com.queryquest.progress.SessionProgress.HintRefusal;
import com.queryquest.progress.SessionProgress.HintRefusedException;
import com.queryquest.progress.SessionProgress.SubmitEffect;
import com.queryquest.progress.SessionProgress.WalletEffect;
import com.queryquest.question.Level;
import org.junit.jupiter.api.Test;

/** The hint wallet rules of spec 6.1 and the XP rules of spec 6.2, one test per rule. */
class SessionProgressTest {

    private final GameRules rules = GameRules.defaults();
    private final SessionProgress p = new SessionProgress();

    private int left(Level level) {
        return p.wallet(level, rules).getHintsLeft();
    }

    @Test
    void rule1_eachLevelStartsWithThreeHints() {
        for (Level level : Level.values()) assertEquals(3, left(level));
    }

    @Test
    void rule2_openingAHintCostsOneFromThatLevelOnly() {
        assertEquals(1, p.openNextHint(1, Level.EASY, 3, rules));
        assertEquals(2, left(Level.EASY));
        assertEquals(3, left(Level.MEDIUM));
        assertEquals(3, left(Level.BEGINNER));
    }

    @Test
    void rule2_stepsOpenInOrderAndAllShownIsRefused() {
        assertEquals(1, p.openNextHint(1, Level.EASY, 2, rules));
        assertEquals(2, p.openNextHint(1, Level.EASY, 2, rules));
        HintRefusedException e = assertThrows(HintRefusedException.class, () -> p.openNextHint(1, Level.EASY, 2, rules));
        assertEquals(HintRefusal.ALL_SHOWN, e.getReason());
        assertEquals(1, left(Level.EASY), "a refused hint costs nothing");
        assertEquals(2, p.stepsOpened(1));
    }

    @Test
    void rule3_emptyWalletRefusesHintsInThatLevel() {
        p.openNextHint(1, Level.EASY, 3, rules);
        p.openNextHint(1, Level.EASY, 3, rules);
        p.openNextHint(2, Level.EASY, 3, rules);
        assertEquals(0, left(Level.EASY));
        HintRefusedException e = assertThrows(HintRefusedException.class, () -> p.openNextHint(3, Level.EASY, 3, rules));
        assertEquals(HintRefusal.WALLET_EMPTY, e.getReason());
        assertEquals(0, p.stepsOpened(3));
        // other levels are not affected
        assertEquals(1, p.openNextHint(4, Level.HARD, 3, rules));
    }

    @Test
    void rule4_threeCleanFirstSolvesEarnAHintBack() {
        p.openNextHint(1, Level.EASY, 3, rules);                       // 2 left, streak 0
        assertEquals(WalletEffect.COUNTED, p.recordSubmit(10, Level.EASY, true, rules).walletEffect());
        assertEquals(WalletEffect.COUNTED, p.recordSubmit(11, Level.EASY, true, rules).walletEffect());
        assertEquals(2, left(Level.EASY));
        assertEquals(WalletEffect.EARNED_HINT, p.recordSubmit(12, Level.EASY, true, rules).walletEffect());
        assertEquals(3, left(Level.EASY));
        assertEquals(0, p.wallet(Level.EASY, rules).getNoHintStreak(), "streak goes back to 0");
    }

    @Test
    void rule4_openingAHintResetsTheStreak() {
        p.recordSubmit(10, Level.EASY, true, rules);
        p.recordSubmit(11, Level.EASY, true, rules);
        assertEquals(2, p.wallet(Level.EASY, rules).getNoHintStreak());
        p.openNextHint(12, Level.EASY, 3, rules);
        assertEquals(0, p.wallet(Level.EASY, rules).getNoHintStreak());
    }

    @Test
    void rule4_solveWithAHintDoesNotCount() {
        p.openNextHint(10, Level.EASY, 3, rules);
        SubmitEffect e = p.recordSubmit(10, Level.EASY, true, rules);
        assertEquals(WalletEffect.USED_HINT, e.walletEffect());
        assertEquals(0, p.wallet(Level.EASY, rules).getNoHintStreak());
    }

    @Test
    void rule4_wrongSubmitsDoNotResetTheStreak() {
        p.recordSubmit(10, Level.EASY, true, rules);
        assertEquals(WalletEffect.NONE, p.recordSubmit(11, Level.EASY, false, rules).walletEffect());
        assertEquals(1, p.wallet(Level.EASY, rules).getNoHintStreak());
    }

    @Test
    void rule4_reSolvingDoesNotCount() {
        p.recordSubmit(10, Level.EASY, true, rules);
        SubmitEffect again = p.recordSubmit(10, Level.EASY, true, rules);
        assertEquals(WalletEffect.ALREADY_SOLVED, again.walletEffect());
        assertEquals(0, again.xpGained());
        assertEquals(1, p.wallet(Level.EASY, rules).getNoHintStreak());
    }

    @Test
    void rule4_streakIsPerLevel() {
        p.recordSubmit(10, Level.EASY, true, rules);
        p.recordSubmit(11, Level.MEDIUM, true, rules);
        assertEquals(1, p.wallet(Level.EASY, rules).getNoHintStreak());
        assertEquals(1, p.wallet(Level.MEDIUM, rules).getNoHintStreak());
    }

    @Test
    void rule5_fullWalletStreakGivesNothingAndResets() {
        p.recordSubmit(10, Level.EASY, true, rules);
        p.recordSubmit(11, Level.EASY, true, rules);
        assertEquals(WalletEffect.ALREADY_FULL, p.recordSubmit(12, Level.EASY, true, rules).walletEffect());
        assertEquals(3, left(Level.EASY));
        assertEquals(0, p.wallet(Level.EASY, rules).getNoHintStreak());
    }

    @Test
    void xp_cleanFirstTrySolveGetsBothBonuses() {
        SubmitEffect e = p.recordSubmit(10, Level.EASY, true, rules);
        assertEquals(10 + 5 + 5, e.xpGained());
        assertTrue(e.firstSolve());
        assertEquals(20, p.getXp());
    }

    @Test
    void xp_afterAWrongSubmitAndWithAHint() {
        p.recordSubmit(10, Level.MEDIUM, false, rules);
        p.openNextHint(10, Level.MEDIUM, 3, rules);
        SubmitEffect e = p.recordSubmit(10, Level.MEDIUM, true, rules);
        assertEquals(20, e.xpGained(), "no bonuses: not first try, hint used");
    }

    @Test
    void xp_perLevelAmounts() {
        assertEquals(15, p.recordSubmit(1, Level.BEGINNER, true, rules).xpGained());
        assertEquals(50, p.recordSubmit(2, Level.INTERVIEW, true, rules).xpGained());
    }

    @Test
    void status_notStartedAttemptedSolved() {
        assertEquals("not-started", p.status(10));
        p.recordSubmit(10, Level.EASY, false, rules);
        assertEquals("attempted", p.status(10));
        p.recordSubmit(10, Level.EASY, true, rules);
        assertEquals("solved", p.status(10));
        assertTrue(p.isSolved(10));
        assertFalse(p.isSolved(11));
    }

    @Test
    void lastLevelFollowsActivity() {
        p.openNextHint(1, Level.HARD, 3, rules);
        assertEquals(Level.HARD, p.getLastLevel());
        p.recordSubmit(2, Level.EASY, false, rules);
        assertEquals(Level.EASY, p.getLastLevel());
    }
}
