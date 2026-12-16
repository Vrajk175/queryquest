package com.queryquest.question;

import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Reads published questions for the practice pages. */
@Service
@Transactional(readOnly = true)
public class QuestionService {

    private static final Comparator<Question> DISPLAY_ORDER =
            Comparator.comparing(Question::getLevel).thenComparingInt(Question::getSortOrder);

    private final QuestionRepository questions;
    private final TopicRepository topics;

    public QuestionService(QuestionRepository questions, TopicRepository topics) {
        this.questions = questions;
        this.topics = topics;
    }

    /**
     * Published questions filtered by level and/or topic (both optional),
     * sorted by level, then by their position within the level.
     */
    public List<Question> findPublished(Optional<Level> level, Optional<String> topicSlug) {
        return questions.findAllWithTopicsByStatus(QuestionStatus.PUBLISHED).stream()
                .filter(q -> level.map(l -> q.getLevel() == l).orElse(true))
                .filter(q -> topicSlug.map(slug -> q.getTopics().stream()
                        .anyMatch(t -> t.getSlug().equals(slug))).orElse(true))
                .sorted(DISPLAY_ORDER)
                .toList();
    }

    /** Number of published questions per level, for the level tabs. */
    public Map<Level, Long> countByLevel() {
        Map<Level, Long> counts = new EnumMap<>(Level.class);
        for (Level level : Level.values()) counts.put(level, 0L);
        for (Question q : questions.findAllWithTopicsByStatus(QuestionStatus.PUBLISHED)) {
            counts.merge(q.getLevel(), 1L, Long::sum);
        }
        return counts;
    }

    public List<Topic> allTopics() {
        return topics.findAllByOrderByNameAsc();
    }

    /** @throws ResponseStatusException 404 if there is no published question with this slug */
    public Question getPublished(String slug) {
        return questions.findBySlugAndStatus(slug, QuestionStatus.PUBLISHED)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Question not found"));
    }
}
