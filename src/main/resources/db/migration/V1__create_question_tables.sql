-- App database: questions, topics and hints.
-- (Users, progress, bookmarks etc. are added by later migrations in later modules.)

CREATE TABLE topics (
    id   BIGSERIAL PRIMARY KEY,
    slug VARCHAR(50)  NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL
);

CREATE TABLE questions (
    id                BIGSERIAL PRIMARY KEY,
    slug              VARCHAR(100) NOT NULL UNIQUE,
    title             VARCHAR(200) NOT NULL,
    level             VARCHAR(20)  NOT NULL,   -- BEGINNER, EASY, MEDIUM, HARD, INTERVIEW
    track             VARCHAR(20),             -- DEVELOPER or DATA (interview questions only)
    dataset_schema    VARCHAR(63)  NOT NULL,   -- schema in the sandbox DB, e.g. food_delivery
    requester         VARCHAR(100) NOT NULL,   -- who is "asking" in the story
    story             TEXT         NOT NULL,
    solution_sql      TEXT         NOT NULL,
    ordered_result    BOOLEAN      NOT NULL DEFAULT FALSE,  -- must rows be in the same order?
    status            VARCHAR(20)  NOT NULL DEFAULT 'DRAFT', -- DRAFT, REVIEWED, PUBLISHED
    interview_pattern VARCHAR(100),
    explanation       TEXT         NOT NULL,
    sort_order        INTEGER      NOT NULL DEFAULT 0,
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT chk_level  CHECK (level IN ('BEGINNER', 'EASY', 'MEDIUM', 'HARD', 'INTERVIEW')),
    CONSTRAINT chk_status CHECK (status IN ('DRAFT', 'REVIEWED', 'PUBLISHED')),
    CONSTRAINT chk_track  CHECK (track IS NULL OR track IN ('DEVELOPER', 'DATA'))
);

CREATE TABLE question_topics (
    question_id BIGINT NOT NULL REFERENCES questions(id) ON DELETE CASCADE,
    topic_id    BIGINT NOT NULL REFERENCES topics(id),
    PRIMARY KEY (question_id, topic_id)
);

CREATE TABLE hints (
    id          BIGSERIAL PRIMARY KEY,
    question_id BIGINT  NOT NULL REFERENCES questions(id) ON DELETE CASCADE,
    layer       INTEGER NOT NULL CHECK (layer BETWEEN 1 AND 3),
    body        TEXT    NOT NULL,
    UNIQUE (question_id, layer)
);

CREATE INDEX idx_questions_level_status ON questions(level, status);
