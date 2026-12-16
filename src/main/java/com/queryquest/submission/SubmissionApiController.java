package com.queryquest.submission;

import com.queryquest.common.GameRules;
import com.queryquest.hints.HintService;
import com.queryquest.hints.WalletView;
import com.queryquest.progress.SessionProgress;
import com.queryquest.question.Question;
import com.queryquest.question.QuestionService;
import com.queryquest.sandbox.QueryResult;
import java.util.List;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** JSON endpoints called by solve.js. */
@RestController
@RequestMapping("/api/questions/{slug}")
public class SubmissionApiController {

    private final QuestionService questionService;
    private final SubmissionService submissionService;
    private final HintService hintService;
    private final SessionProgress progress;
    private final GameRules rules;

    public SubmissionApiController(QuestionService questionService, SubmissionService submissionService,
                                   HintService hintService, SessionProgress progress, GameRules rules) {
        this.questionService = questionService;
        this.submissionService = submissionService;
        this.hintService = hintService;
        this.progress = progress;
        this.rules = rules;
    }

    @PostMapping("/run")
    public ResultView run(@PathVariable String slug, @RequestBody SqlRequest request) {
        Question question = questionService.getPublished(slug);
        return ResultView.of(submissionService.run(question, request.sql()));
    }

    @PostMapping("/submit")
    public SubmitResponse submit(@PathVariable String slug, @RequestBody SqlRequest request) {
        Question question = questionService.getPublished(slug);
        SubmissionService.SubmitOutcome outcome = submissionService.submit(question, request.sql());
        boolean correct = outcome.comparison().correct();
        // XP and the hint wallet are decided here, on the server (spec 10.2)
        SessionProgress.SubmitEffect effect = progress.recordSubmit(question.getId(), question.getLevel(), correct, rules);
        return new SubmitResponse(
                correct,
                outcome.comparison().message(),
                ResultView.of(outcome.mine()),
                correct ? null : ResultView.of(outcome.expected()),   // expected output only when wrong
                correct ? question.getSolutionSql() : null,           // solution only after solving
                correct ? question.getExplanation() : null,
                effect.xpGained(),
                progress.getXp(),
                correct ? hintService.messageAfterCorrect(question.getLevel(), effect.walletEffect()) : null,
                hintService.wallet(question.getLevel()));
    }

    // ---------- request / response shapes ----------

    public record SqlRequest(String sql) {
    }

    public record ResultView(List<String> columns, List<List<String>> rows, int rowCount,
                             boolean truncated, long millis) {
        static ResultView of(QueryResult r) {
            return new ResultView(r.columns(), r.rows(), r.rowCount(), r.truncated(), r.millis());
        }
    }

    public record SubmitResponse(boolean correct, String message, ResultView yours, ResultView expected,
                                 String solution, String explanation,
                                 int xpGained, int totalXp, String hintMessage, WalletView wallet) {
    }

}
