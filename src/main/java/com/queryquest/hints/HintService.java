package com.queryquest.hints;

import com.queryquest.common.ApiException;
import com.queryquest.common.GameRules;
import com.queryquest.progress.SessionProgress;
import com.queryquest.progress.SessionProgress.WalletEffect;
import com.queryquest.question.Hint;
import com.queryquest.question.Level;
import com.queryquest.question.Question;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/**
 * The hint wallet per level (spec 6.1). The server decides; the browser only displays.
 * Hint text is only ever sent for steps the user has opened (and paid for).
 */
@Service
public class HintService {

    private final SessionProgress progress;
    private final GameRules rules;

    public HintService(SessionProgress progress, GameRules rules) {
        this.progress = progress;
        this.rules = rules;
    }

    public WalletView wallet(Level level) {
        return WalletView.of(level, progress.wallet(level, rules), rules);
    }

    /** Hint steps of this question that the user has already opened (free to see again). */
    public List<Hint> openedSteps(Question question) {
        int opened = progress.stepsOpened(question.getId());
        return question.getHints().stream().limit(opened).toList();
    }

    /**
     * Opens the next step and charges the wallet of the question's level.
     *
     * @throws ApiException 403 if the wallet is empty, 400 if every step is already open
     */
    public Hint openNext(Question question) {
        List<Hint> hints = question.getHints();
        Level level = question.getLevel();
        try {
            int step = progress.openNextHint(question.getId(), level, hints.size(), rules);
            return hints.get(step - 1);
        } catch (SessionProgress.HintRefusedException e) {
            if (e.getReason() == SessionProgress.HintRefusal.ALL_SHOWN) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "All hints for this question are already shown.");
            }
            throw new ApiException(HttpStatus.FORBIDDEN, noHintsLeftMessage(wallet(level)));
        }
    }

    /** "No hints left in Easy. Solve 3 in a row without hints to earn one." */
    public static String noHintsLeftMessage(WalletView wallet) {
        return "No hints left in " + wallet.levelLabel() + ". Solve " + wallet.solvesToEarn()
                + " in a row without hints to earn one.";
    }

    /** The hint-wallet line in the green result panel (spec 5.7). Null when there is nothing to say. */
    public String messageAfterCorrect(Level level, WalletEffect effect) {
        WalletView w = wallet(level);
        String in = " in " + w.levelLabel();
        return switch (effect) {
            case NONE -> null;
            case ALREADY_SOLVED -> "You had already solved this question, so it doesn't count towards earning a hint back.";
            case USED_HINT -> "You used a hint here, so your no-hint run" + in + " starts again.";
            case EARNED_HINT -> w.streakTarget() + " in a row without hints: +1 hint" + in + "!";
            case ALREADY_FULL -> w.streakTarget() + " in a row without hints! Your hints" + in
                    + " are already full, so there is nothing extra to earn.";
            case COUNTED -> w.isFull()
                    ? "Solved without hints. Your hints" + in + " are full."
                    : w.solvesToEarn() + " more correct answer" + (w.solvesToEarn() == 1 ? "" : "s")
                      + " without hints to earn a hint back" + in + ".";
        };
    }
}
