package com.queryquest.submission;

import com.queryquest.question.Question;
import com.queryquest.question.QuestionRepository;
import com.queryquest.question.QuestionStatus;
import com.queryquest.sandbox.QueryException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * On startup, runs every published question's solution once.
 * This warms the expected-result cache and logs a clear warning if a solution is broken,
 * so a bad question is noticed before a user hits it.
 */
@Component
public class StartupQuestionCheck implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(StartupQuestionCheck.class);

    private final QuestionRepository questions;
    private final SubmissionService submissions;

    public StartupQuestionCheck(QuestionRepository questions, SubmissionService submissions) {
        this.questions = questions;
        this.submissions = submissions;
    }

    @Override
    public void run(ApplicationArguments args) {
        int ok = 0;
        for (Question q : questions.findAllWithTopicsByStatus(QuestionStatus.PUBLISHED)) {
            try {
                submissions.expectedResult(q);
                ok++;
            } catch (QueryException e) {
                log.warn("Solution for question '{}' does not run: {}", q.getSlug(), e.getMessage());
            }
        }
        log.info("Checked published questions: {} solutions ran successfully.", ok);
    }
}
