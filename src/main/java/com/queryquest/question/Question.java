package com.queryquest.question;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "questions")
public class Question {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String slug;

    @Column(nullable = false)
    private String title;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Level level;

    @Enumerated(EnumType.STRING)
    private Track track;

    @Column(name = "dataset_schema", nullable = false)
    private String datasetSchema;

    @Column(nullable = false)
    private String requester;

    @Column(nullable = false)
    private String story;

    @Column(name = "solution_sql", nullable = false)
    private String solutionSql;

    @Column(name = "ordered_result", nullable = false)
    private boolean orderedResult;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private QuestionStatus status;

    @Column(name = "interview_pattern")
    private String interviewPattern;

    @Column(nullable = false)
    private String explanation;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @ManyToMany
    @JoinTable(name = "question_topics",
            joinColumns = @JoinColumn(name = "question_id"),
            inverseJoinColumns = @JoinColumn(name = "topic_id"))
    private Set<Topic> topics = new LinkedHashSet<>();

    // A Set, not a List: topics and hints are loaded in one query, and a List would
    // keep one copy of each hint per topic (2 topics x 3 hints = 6 "hints").
    @OneToMany(mappedBy = "question")
    @OrderBy("layer ASC")
    private Set<Hint> hints = new LinkedHashSet<>();

    protected Question() {
        // for JPA
    }

    /** Topics sorted by name, for consistent display. */
    public List<Topic> getSortedTopics() {
        List<Topic> list = new ArrayList<>(topics);
        list.sort(Comparator.comparing(Topic::getName));
        return list;
    }

    public Long getId() { return id; }
    public String getSlug() { return slug; }
    public String getTitle() { return title; }
    public Level getLevel() { return level; }
    public Track getTrack() { return track; }
    public String getDatasetSchema() { return datasetSchema; }
    public String getRequester() { return requester; }
    public String getStory() { return story; }
    public String getSolutionSql() { return solutionSql; }
    public boolean isOrderedResult() { return orderedResult; }
    public QuestionStatus getStatus() { return status; }
    public String getInterviewPattern() { return interviewPattern; }
    public String getExplanation() { return explanation; }
    public int getSortOrder() { return sortOrder; }
    public Set<Topic> getTopics() { return topics; }
    /** Hints sorted by layer (1 = nudge, 2 = concept, 3 = query skeleton). */
    public List<Hint> getHints() {
        List<Hint> list = new ArrayList<>(hints);
        list.sort(Comparator.comparingInt(Hint::getLayer));
        return list;
    }
}
