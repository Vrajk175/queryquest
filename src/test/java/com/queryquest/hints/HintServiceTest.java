package com.queryquest.hints;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.queryquest.common.GameRules;
import com.queryquest.progress.Badge;
import com.queryquest.progress.SessionProgress;
import com.queryquest.progress.SessionProgress.WalletEffect;
import com.queryquest.question.Level;
import org.junit.jupiter.api.Test;

/** The plain-language messages of spec 5.6 / 5.7, and badges (spec 6.4). */
class HintServiceTest {

    private final GameRules rules = GameRules.defaults();
    private final SessionProgress progress = new SessionProgress();
    private final HintService service = new HintService(progress, rules);

    @Test
    void walletViewAndTooltip() {
        progress.openNextHint(1, Level.EASY, 3, rules);
        WalletView w = service.wallet(Level.EASY);
        assertEquals("easy", w.level());
        assertEquals(2, w.hintsLeft());
        assertEquals("Easy: 2 of 3 hints left", w.tooltip());
        assertEquals("Solve 3 more in a row without hints to earn one back.", w.earnMessage());
    }

    @Test
    void noHintsLeftMessage() {
        for (int i = 0; i < 3; i++) progress.openNextHint(i, Level.EASY, 3, rules);
        assertEquals("No hints left in Easy. Solve 3 in a row without hints to earn one.",
                HintService.noHintsLeftMessage(service.wallet(Level.EASY)));
    }

    @Test
    void messagesAfterCorrect() {
        progress.openNextHint(99, Level.EASY, 3, rules);   // wallet 2 of 3, so earning is possible
        progress.recordSubmit(1, Level.EASY, true, rules);
        assertEquals("2 more correct answers without hints to earn a hint back in Easy.",
                service.messageAfterCorrect(Level.EASY, WalletEffect.COUNTED));
        progress.recordSubmit(2, Level.EASY, true, rules);
        assertEquals("1 more correct answer without hints to earn a hint back in Easy.",
                service.messageAfterCorrect(Level.EASY, WalletEffect.COUNTED));
        assertEquals("3 in a row without hints: +1 hint in Easy!",
                service.messageAfterCorrect(Level.EASY, WalletEffect.EARNED_HINT));
        assertEquals("You used a hint here, so your no-hint run in Easy starts again.",
                service.messageAfterCorrect(Level.EASY, WalletEffect.USED_HINT));
        assertNull(service.messageAfterCorrect(Level.EASY, WalletEffect.NONE));
    }

    @Test
    void fullWalletMessage() {
        assertEquals("Solved without hints. Your hints in Medium are full.",
                service.messageAfterCorrect(Level.MEDIUM, WalletEffect.COUNTED));
    }

    @Test
    void badges() {
        assertNull(Badge.earned(0, 10));
        assertEquals(Badge.BRONZE, Badge.next(0, 10));
        assertEquals(Badge.BRONZE, Badge.earned(3, 10));
        assertEquals(Badge.SILVER, Badge.earned(6, 10));
        assertEquals(Badge.GOLD, Badge.earned(10, 10));
        assertNull(Badge.next(10, 10));
        assertNull(Badge.earned(0, 0), "a level with no questions has no badge");
    }
}
