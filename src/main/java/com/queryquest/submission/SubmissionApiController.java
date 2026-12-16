package com.queryquest.submission;

import com.queryquest.question.Hint;
import com.queryquest.question.Question;
import com.queryquest.question.QuestionService;
import com.queryquest.sandbox.QueryResult;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

/** JSON endpoints called by solve.js. */
@RestController
@RequestMapping("/api/questions/{slug}")
public class SubmissionApiController {

    private final QuestionService questionService;
    private final SubmissionService submissionService;

    public SubmissionApiController(QuestionService questionService, SubmissionService submissionService) {
        this.questionService = questionService;
        this.submissionService = submissionService;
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
        return new SubmitResponse(
                correct,
                outcome.comparison().message(),
                ResultView.of(outcome.mine()),
                correct ? null : ResultView.of(outcome.expected()),   // expected output only when wrong
                correct ? question.getSolutionSql() : null,           // solution only after solving
                correct ? question.getExplanation() : null);
    }

    @GetMapping("/hints/{layer}")
    public HintResponse hint(@PathVariable String slug, @PathVariable int layer) {
        Question question = questionService.getPublished(slug);
        List<Hint> hints = question.getHints();
        return hints.stream()
                .filter(h -> h.getLayer() == layer)
                .findFirst()
                .map(h -> new HintResponse(h.getLayer(), h.getBody(), hints.size()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "No such hint"));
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
                                 String solution, String explanation) {
    }

    public record HintResponse(int layer, String body, int totalLayers) {
    }
}
