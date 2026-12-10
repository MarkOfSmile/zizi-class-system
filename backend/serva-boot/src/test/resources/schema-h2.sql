DROP TABLE IF EXISTS cs_reading_record;
DROP TABLE IF EXISTS cs_lesson_sentence;
DROP TABLE IF EXISTS cs_lesson;
DROP TABLE IF EXISTS cs_textbook;
DROP TABLE IF EXISTS cs_note;
DROP TABLE IF EXISTS cs_user;

CREATE TABLE cs_user
(
    id         BIGINT PRIMARY KEY,
    phone      VARCHAR(20) NOT NULL,
    nickname   VARCHAR(50),
    is_admin   SMALLINT    NOT NULL DEFAULT 0,
    created_at TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted    SMALLINT    NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX uk_cs_user_phone ON cs_user (phone);

CREATE TABLE cs_note
(
    id            BIGINT PRIMARY KEY,
    user_id       BIGINT       NOT NULL,
    title         VARCHAR(100) NOT NULL,
    content       TEXT,
    attachment_id VARCHAR(128),
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted       SMALLINT     NOT NULL DEFAULT 0
);

CREATE INDEX idx_cs_note_user_created ON cs_note (user_id, created_at);

CREATE TABLE cs_textbook
(
    id         BIGINT PRIMARY KEY,
    grade      SMALLINT    NOT NULL,
    semester   SMALLINT    NOT NULL,
    name       VARCHAR(20) NOT NULL,
    created_at TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted    SMALLINT    NOT NULL DEFAULT 0
);

-- H2 不支持部分唯一索引：使用普通索引，唯一性由 core 校验与 PG 部分唯一索引保证
CREATE INDEX idx_cs_textbook_grade_semester ON cs_textbook (grade, semester);

CREATE TABLE cs_lesson
(
    id                 BIGINT PRIMARY KEY,
    textbook_id        BIGINT       NOT NULL,
    unit_name          VARCHAR(50)  NOT NULL,
    unit_sort          INTEGER      NOT NULL,
    title              VARCHAR(50)  NOT NULL,
    content            TEXT         NOT NULL,
    sentence_count     INTEGER      NOT NULL DEFAULT 0,
    audio_file_id      VARCHAR(128),
    audio_file_name    VARCHAR(255),
    audio_content_type VARCHAR(64),
    audio_size         BIGINT,
    audio_duration_ms  INTEGER,
    audio_uploaded_at  TIMESTAMP,
    audio_ready        SMALLINT     NOT NULL DEFAULT 0,
    created_at         TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at         TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted            SMALLINT     NOT NULL DEFAULT 0
);

CREATE INDEX idx_cs_lesson_textbook ON cs_lesson (textbook_id, unit_sort, created_at);

CREATE TABLE cs_lesson_sentence
(
    id         BIGINT PRIMARY KEY,
    lesson_id  BIGINT      NOT NULL,
    seq        INTEGER     NOT NULL,
    text       TEXT        NOT NULL,
    start_ms   INTEGER,
    end_ms     INTEGER,
    created_at TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted    SMALLINT    NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX uk_cs_lesson_sentence_lesson_seq ON cs_lesson_sentence (lesson_id, seq);

CREATE INDEX idx_cs_lesson_sentence_lesson ON cs_lesson_sentence (lesson_id, seq);

CREATE TABLE cs_reading_record
(
    id                BIGINT PRIMARY KEY,
    user_id           BIGINT      NOT NULL,
    lesson_id         BIGINT      NOT NULL,
    textbook_name     VARCHAR(20) NOT NULL,
    unit_name         VARCHAR(50) NOT NULL,
    lesson_title      VARCHAR(50) NOT NULL,
    total_score       SMALLINT    NOT NULL,
    practiced_count   SMALLINT    NOT NULL,
    total_count       SMALLINT    NOT NULL,
    completed         SMALLINT    NOT NULL DEFAULT 0,
    sentence_snapshot TEXT        NOT NULL,
    practiced_at      TIMESTAMP   NOT NULL,
    created_at        TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted           SMALLINT    NOT NULL DEFAULT 0
);

CREATE INDEX idx_cs_reading_record_user_time ON cs_reading_record (user_id, practiced_at);

CREATE INDEX idx_cs_reading_record_user_lesson ON cs_reading_record (user_id, lesson_id, practiced_at);