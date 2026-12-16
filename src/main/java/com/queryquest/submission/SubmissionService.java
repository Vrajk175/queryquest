package com.queryquest.submission;

import com.queryquest.question.Question;
import com.queryquest.sandbox.ComparisonResult;
import com.queryquest.sandbox.QueryResult;
import com.queryquest.sandbox.QueryRunner;
import com.queryquest.sandbox.QueryValidator;
import com.queryquest.sandbox.ResultComparator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

/**
 * Run = validate + execute, nothing saved.
 * Submit = validate + execute + compare with the expected result.
 *
 * Later modules add saving submissions, progress, XP and hints here.
 */
@Service
public class SubmissionService {

    private final QueryValidator validator;
    private final QueryRunner runner;
    private final ResultComparator comparator;

    /** Expected results per question id. Practice data never changes while the app runs. */
    private final Map<Long, QueryResult> expectedCache = new ConcurrentHashMap<>();

    public SubmissionService(QueryValidator validator, QueryRunner runner, ResultComparator comparator) {
        this.validator = validator;
        this.runner = runner;
        this.comparator = comparator;
    }

    public QueryResult run(Question question, String sql) {
        String cleaned = validator.validate(sql);
        return runner.run(question.getDatasetSchema(), cleaned);
    }

    public SubmitOutcome submit(Question question, String sql) {
        QueryResult mine = run(question, sql);
        QueryResult expected = expectedResult(question);
        ComparisonResult comparison = comparator.compare(expected, mine, question.isOrderedResult());
        return new SubmitOutcome(comparison, mine, expected);
    }

    /** Runs the reference solution once and remembers the result. */
    public QueryResult expectedResult(Question question) {
        return expectedCache.computeIfAbsent(question.getId(),
                id -> runner.run(question.getDatasetSchema(), validator.validate(question.getSolutionSql())));
    }

    public record SubmitOutcome(ComparisonResult comparison, QueryResult mine, QueryResult expected) {
    }
}
