package com.queryquest.hints;

import com.queryquest.common.ApiException;
import com.queryquest.question.Hint;
import com.queryquest.question.Level;
import com.queryquest.question.Question;
import com.queryquest.question.QuestionService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Hint endpoints from spec 10.3, used by solve.js. */
@RestController
public class HintApiController {

    private final QuestionService questionService;
    private final HintService hintService;

    public HintApiController(QuestionService questionService, HintService hintService) {
        this.questionService = questionService;
        this.hintService = hintService;
    }

    /** Opens the next hint step; costs 1 from the level's wallet. 403 if the wallet is empty. */
    @PostMapping("/api/questions/{slug}/hints/next")
    public HintStepResponse next(@PathVariable String slug) {
        Question question = questionService.getPublished(slug);
        Hint hint = hintService.openNext(question);
        return new HintStepResponse(hint.getLayer(), hint.getBody(), question.getHints().size(),
                hintService.wallet(question.getLevel()));
    }

    /** Steps already opened (free to see again) + wallet state. */
    @GetMapping("/api/questions/{slug}/hints")
    public OpenedHintsResponse opened(@PathVariable String slug) {
        Question question = questionService.getPublished(slug);
        List<StepView> steps = hintService.openedSteps(question).stream()
                .map(h -> new StepView(h.getLayer(), h.getBody()))
                .toList();
        return new OpenedHintsResponse(steps, question.getHints().size(), hintService.wallet(question.getLevel()));
    }

    /** Wallet state of one level, e.g. /api/hints/wallet?level=easy */
    @GetMapping("/api/hints/wallet")
    public WalletView wallet(@RequestParam String level) {
        Level parsed = Level.fromParam(level)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Unknown level: " + level));
        return hintService.wallet(parsed);
    }

    public record HintStepResponse(int step, String body, int totalSteps, WalletView wallet) {
    }

    public record StepView(int step, String body) {
    }

    public record OpenedHintsResponse(List<StepView> opened, int totalSteps, WalletView wallet) {
    }
}
