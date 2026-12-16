package com.queryquest.question;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** One hint layer: 1 = nudge, 2 = concept, 3 = query skeleton. */
@Entity
@Table(name = "hints")
public class Hint {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "question_id")
    private Question question;

    @Column(nullable = false)
    private int layer;

    @Column(nullable = false)
    private String body;

    protected Hint() {
        // for JPA
    }

    public Long getId() {
        return id;
    }

    public int getLayer() {
        return layer;
    }

    public String getBody() {
        return body;
    }
}
