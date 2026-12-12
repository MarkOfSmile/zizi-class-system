DROP TABLE IF EXISTS cs_weekly_summary_row;
DROP TABLE IF EXISTS cs_weekly_summary;
DROP TABLE IF EXISTS cs_homework_writing_photo;
DROP TABLE IF EXISTS cs_homework_writing;
DROP TABLE IF EXISTS cs_homework_sentence_result;
DROP TABLE IF EXISTS cs_homework_listen_progress;
DROP TABLE IF EXISTS cs_homework_task_status;
DROP TABLE IF EXISTS cs_homework_lesson;
DROP TABLE IF EXISTS cs_homework_class;
DROP TABLE IF EXISTS cs_homework;
DROP TABLE IF EXISTS cs_class_member;
DROP TABLE IF EXISTS cs_class_teacher;
DROP TABLE IF EXISTS cs_class;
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
    is_teacher SMALLINT    NOT NULL DEFAULT 0,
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

-- ---------------------------------------------------------------------------
-- REQ-002 班级朗读作业：H2 不支持部分唯一索引，唯一性由 core 校验与 PG 部分唯一索引保证
-- ---------------------------------------------------------------------------

CREATE TABLE cs_class
(
    id          BIGINT PRIMARY KEY,
    teacher_id  BIGINT      NOT NULL,
    name        VARCHAR(20) NOT NULL,
    invite_code VARCHAR(16) NOT NULL,
    created_at  TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted     SMALLINT    NOT NULL DEFAULT 0
);

CREATE INDEX idx_cs_class_teacher_name ON cs_class (teacher_id, name);
CREATE INDEX idx_cs_class_invite_code ON cs_class (invite_code);

CREATE TABLE cs_class_teacher
(
    id         BIGINT PRIMARY KEY,
    class_id   BIGINT    NOT NULL,
    user_id    BIGINT    NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted    SMALLINT  NOT NULL DEFAULT 0
);

CREATE INDEX idx_cs_class_teacher_class_user ON cs_class_teacher (class_id, user_id);
CREATE INDEX idx_cs_class_teacher_user ON cs_class_teacher (user_id);

CREATE TABLE cs_class_member
(
    id           BIGINT PRIMARY KEY,
    class_id     BIGINT      NOT NULL,
    user_id      BIGINT,
    display_name VARCHAR(20) NOT NULL,
    name_sort    VARCHAR(64) NOT NULL,
    joined       SMALLINT    NOT NULL DEFAULT 0,
    joined_at    TIMESTAMP,
    created_at   TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted      SMALLINT    NOT NULL DEFAULT 0
);

CREATE INDEX idx_cs_class_member_class ON cs_class_member (class_id, joined);
CREATE INDEX idx_cs_class_member_user ON cs_class_member (user_id);

CREATE TABLE cs_homework
(
    id                  BIGINT PRIMARY KEY,
    teacher_id          BIGINT       NOT NULL,
    title               VARCHAR(50)  NOT NULL,
    writing_requirement VARCHAR(200) NOT NULL,
    due_at              TIMESTAMP    NOT NULL,
    published_at        TIMESTAMP    NOT NULL,
    lesson_version      INTEGER      NOT NULL DEFAULT 1,
    created_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at          TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted             SMALLINT     NOT NULL DEFAULT 0
);

CREATE INDEX idx_cs_homework_teacher_time ON cs_homework (teacher_id, published_at);
CREATE INDEX idx_cs_homework_published ON cs_homework (published_at);

CREATE TABLE cs_homework_class
(
    id          BIGINT PRIMARY KEY,
    homework_id BIGINT    NOT NULL,
    class_id    BIGINT    NOT NULL,
    created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted     SMALLINT  NOT NULL DEFAULT 0
);

CREATE INDEX idx_cs_homework_class_homework ON cs_homework_class (homework_id, class_id);
CREATE INDEX idx_cs_homework_class_class ON cs_homework_class (class_id, homework_id);

CREATE TABLE cs_homework_lesson
(
    id                 BIGINT PRIMARY KEY,
    homework_id        BIGINT       NOT NULL,
    lesson_id          BIGINT,
    textbook_name      VARCHAR(20)  NOT NULL,
    unit_name          VARCHAR(50)  NOT NULL,
    lesson_title       VARCHAR(50)  NOT NULL,
    sort               INTEGER      NOT NULL,
    audio_file_id      VARCHAR(128),
    audio_version      VARCHAR(128),
    audio_file_name    VARCHAR(255),
    audio_content_type VARCHAR(64),
    audio_size         BIGINT,
    audio_duration_ms  INTEGER,
    audio_ready        SMALLINT     NOT NULL DEFAULT 0,
    sentence_snapshot  TEXT         NOT NULL,
    created_at         TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at         TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted            SMALLINT     NOT NULL DEFAULT 0
);

CREATE INDEX idx_cs_homework_lesson_homework ON cs_homework_lesson (homework_id, sort);

CREATE TABLE cs_homework_task_status
(
    id                BIGINT PRIMARY KEY,
    homework_id       BIGINT    NOT NULL,
    user_id           BIGINT    NOT NULL,
    task_type         SMALLINT  NOT NULL,
    status            SMALLINT  NOT NULL DEFAULT 0,
    submitted_version INTEGER,
    submitted_at      TIMESTAMP,
    created_at        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted           SMALLINT  NOT NULL DEFAULT 0
);

CREATE INDEX idx_cs_homework_task ON cs_homework_task_status (homework_id, user_id, task_type);

CREATE TABLE cs_homework_listen_progress
(
    id                 BIGINT PRIMARY KEY,
    homework_id        BIGINT    NOT NULL,
    user_id            BIGINT    NOT NULL,
    homework_lesson_id BIGINT    NOT NULL,
    listened_ms        INTEGER   NOT NULL DEFAULT 0,
    completed          SMALLINT  NOT NULL DEFAULT 0,
    created_at         TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at         TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted            SMALLINT  NOT NULL DEFAULT 0
);

CREATE INDEX idx_cs_homework_listen ON cs_homework_listen_progress (homework_id, user_id, homework_lesson_id);

CREATE TABLE cs_homework_sentence_result
(
    id                 BIGINT PRIMARY KEY,
    homework_id        BIGINT    NOT NULL,
    user_id            BIGINT    NOT NULL,
    task_type          SMALLINT  NOT NULL,
    homework_lesson_id BIGINT    NOT NULL,
    seq                INTEGER   NOT NULL,
    text_snapshot      TEXT      NOT NULL,
    attempts           INTEGER   NOT NULL DEFAULT 0,
    best_words         TEXT,
    best_problem_words TEXT,
    best_problem_count INTEGER,
    best_correct_count INTEGER,
    best_attempt_at    TIMESTAMP,
    last_words         TEXT,
    last_attempt_at    TIMESTAMP,
    created_at         TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at         TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted            SMALLINT  NOT NULL DEFAULT 0
);

CREATE INDEX idx_cs_homework_sentence ON cs_homework_sentence_result
    (homework_id, user_id, task_type, homework_lesson_id, seq);

CREATE TABLE cs_homework_writing
(
    id           BIGINT PRIMARY KEY,
    homework_id  BIGINT    NOT NULL,
    user_id      BIGINT    NOT NULL,
    status       SMALLINT  NOT NULL DEFAULT 0,
    submitted_at TIMESTAMP,
    graded_at    TIMESTAMP,
    graded_by    BIGINT,
    created_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted      SMALLINT  NOT NULL DEFAULT 0
);

CREATE INDEX idx_cs_homework_writing ON cs_homework_writing (homework_id, user_id);

CREATE TABLE cs_homework_writing_photo
(
    id           BIGINT PRIMARY KEY,
    writing_id   BIGINT       NOT NULL,
    file_id      VARCHAR(128) NOT NULL,
    file_name    VARCHAR(255) NOT NULL,
    content_type VARCHAR(64)  NOT NULL,
    size         BIGINT       NOT NULL,
    sort         INTEGER      NOT NULL,
    created_at   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted      SMALLINT     NOT NULL DEFAULT 0
);

CREATE INDEX idx_cs_homework_writing_photo ON cs_homework_writing_photo (writing_id, sort);

CREATE TABLE cs_weekly_summary
(
    id           BIGINT PRIMARY KEY,
    class_id     BIGINT    NOT NULL,
    week_start   DATE      NOT NULL,
    week_end     DATE      NOT NULL,
    status       SMALLINT  NOT NULL DEFAULT 0,
    lesson_names TEXT      NOT NULL,
    generated_at TIMESTAMP NOT NULL,
    finalized_at TIMESTAMP,
    created_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted      SMALLINT  NOT NULL DEFAULT 0
);

CREATE INDEX idx_cs_weekly_summary_class ON cs_weekly_summary (class_id, week_start);

CREATE TABLE cs_weekly_summary_row
(
    id              BIGINT PRIMARY KEY,
    summary_id      BIGINT      NOT NULL,
    member_id       BIGINT      NOT NULL,
    display_name    VARCHAR(20) NOT NULL,
    name_sort       VARCHAR(64) NOT NULL,
    listen_status   SMALLINT    NOT NULL DEFAULT 2,
    read_status     SMALLINT    NOT NULL DEFAULT 2,
    recite_status   SMALLINT    NOT NULL DEFAULT 2,
    corrections     TEXT,
    detail_snapshot TEXT,
    sort_order      INTEGER     NOT NULL,
    created_at      TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted         SMALLINT    NOT NULL DEFAULT 0
);

CREATE INDEX idx_cs_weekly_summary_row_summary ON cs_weekly_summary_row (summary_id, sort_order);