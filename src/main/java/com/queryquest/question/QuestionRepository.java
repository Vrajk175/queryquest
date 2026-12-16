package com.queryquest.question;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface QuestionRepository extends JpaRepository<Question, Long> {

    /** All questions with a given status, with their topics loaded (for the practice list). */
    @Query("select distinct q from Question q left join fetch q.topics where q.status = :status")
    List<Question> findAllWithTopicsByStatus(QuestionStatus status);

    /** One question with topics and hints loaded (for the solve page and the API). */
    @EntityGraph(attributePaths = {"topics", "hints"})
    Optional<Question> findBySlugAndStatus(String slug, QuestionStatus status);
}
