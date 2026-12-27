DROP TABLE IF EXISTS cs_assignment_week_row;
DROP TABLE IF EXISTS cs_assignment_week_summary;
DROP TABLE IF EXISTS cs_assignment_tag;
DROP TABLE IF EXISTS cs_assignment_other_file;
DROP TABLE IF EXISTS cs_assignment_other;
DROP TABLE IF EXISTS cs_assignment_recording;
DROP TABLE IF EXISTS cs_assignment_section;
DROP TABLE IF EXISTS cs_assignment_class;
DROP TABLE IF EXISTS cs_assignment;
DROP TABLE IF EXISTS cs_class_textbook;
DROP TABLE IF EXISTS cs_class_join_request;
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

CREATE TABLE cs_class_join_request
(
    id           BIGINT PRIMARY KEY,
    class_id     BIGINT      NOT NULL,
    user_id      BIGINT      NOT NULL,
    display_name VARCHAR(20) NOT NULL,
    status       SMALLINT    NOT NULL DEFAULT 0,
    reviewed_by  BIGINT,
    reviewed_at  TIMESTAMP,
    created_at   TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted      SMALLINT    NOT NULL DEFAULT 0
);

CREATE INDEX uk_cs_class_join_request_pending ON cs_class_join_request (class_id, user_id, status);
CREATE INDEX idx_cs_class_join_request_class ON cs_class_join_request (class_id, status, created_at);
CREATE INDEX idx_cs_class_join_request_user ON cs_class_join_request (user_id, status, created_at);

CREATE TABLE cs_class_textbook
(
    id          BIGINT PRIMARY KEY,
    class_id    BIGINT    NOT NULL,
    textbook_id BIGINT    NOT NULL,
    created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted     SMALLINT  NOT NULL DEFAULT 0
);

CREATE UNIQUE INDEX uk_cs_class_textbook_class_textbook ON cs_class_textbook (class_id, textbook_id);
CREATE INDEX idx_cs_class_textbook_class ON cs_class_textbook (class_id);
CREATE INDEX idx_cs_class_textbook_textbook ON cs_class_textbook (textbook_id);

-- ---------------------------------------------------------------------------
-- REQ-004 用户使用：H2 不支持部分唯一索引，使用普通索引
-- 唯一性由 core 校验与 PG 部分唯一索引保证
-- ---------------------------------------------------------------------------

CREATE TABLE cs_assignment
(
    id                BIGINT PRIMARY KEY,
    teacher_id        BIGINT       NOT NULL,
    title             VARCHAR(50)  NOT NULL,
    read_score_line   INTEGER      NOT NULL DEFAULT 60,
    read_valid_count  INTEGER      NOT NULL DEFAULT 1,
    recite_score_line INTEGER      NOT NULL DEFAULT 60,
    other_description VARCHAR(500) NOT NULL DEFAULT '',
    due_at            TIMESTAMP    NOT NULL,
    published_at      TIMESTAMP    NOT NULL,
    created_at        TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted           SMALLINT     NOT NULL DEFAULT 0
);

CREATE INDEX idx_cs_assignment_teacher_time ON cs_assignment (teacher_id, published_at);
CREATE INDEX idx_cs_assignment_published ON cs_assignment (published_at);

CREATE TABLE cs_assignment_class
(
    id            BIGINT PRIMARY KEY,
    assignment_id BIGINT    NOT NULL,
    class_id      BIGINT    NOT NULL,
    created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted       SMALLINT  NOT NULL DEFAULT 0
);

CREATE INDEX uk_cs_assignment_class ON cs_assignment_class (assignment_id, class_id);
CREATE INDEX idx_cs_assignment_class_class ON cs_assignment_class (class_id, assignment_id);

CREATE TABLE cs_assignment_section
(
    id                      BIGINT PRIMARY KEY,
    assignment_id           BIGINT           NOT NULL,
    source_lesson_id        BIGINT,
    source_page_id          BIGINT,
    source_section_id       BIGINT,
    sort                    INTEGER          NOT NULL,
    textbook_name           VARCHAR(20)      NOT NULL,
    unit_name               VARCHAR(50)      NOT NULL,
    lesson_title            VARCHAR(50)      NOT NULL,
    page_no                 INTEGER          NOT NULL,
    section_code            VARCHAR(10)      NOT NULL,
    section_title           VARCHAR(50)      NOT NULL,
    box_x                   DOUBLE           NOT NULL,
    box_y                   DOUBLE           NOT NULL,
    box_w                   DOUBLE           NOT NULL,
    box_h                   DOUBLE           NOT NULL,
    page_image_file_id      VARCHAR(128),
    page_image_content_type VARCHAR(64),
    page_image_size         BIGINT,
    page_image_width        INTEGER,
    page_image_height       INTEGER,
    audio_file_id           VARCHAR(128),
    audio_file_name         VARCHAR(255),
    audio_content_type      VARCHAR(64),
    audio_size              BIGINT,
    audio_duration_ms       INTEGER,
    text_snapshot           TEXT             NOT NULL DEFAULT '',
    sentence_snapshot       TEXT             NOT NULL DEFAULT '[]',
    read_enabled            SMALLINT         NOT NULL DEFAULT 0,
    recite_enabled          SMALLINT         NOT NULL DEFAULT 0,
    created_at              TIMESTAMP        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at              TIMESTAMP        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted                 SMALLINT         NOT NULL DEFAULT 0
);

CREATE INDEX uk_cs_assignment_section_sort ON cs_assignment_section (assignment_id, sort);
CREATE INDEX idx_cs_assignment_section_read ON cs_assignment_section (assignment_id, read_enabled);
CREATE INDEX idx_cs_assignment_section_recite ON cs_assignment_section (assignment_id, recite_enabled);

CREATE TABLE cs_assignment_recording
(
    id            BIGINT PRIMARY KEY,
    assignment_id BIGINT    NOT NULL,
    user_id       BIGINT    NOT NULL,
    section_id    BIGINT    NOT NULL,
    mode          SMALLINT  NOT NULL,
    system_score  INTEGER,
    teacher_score INTEGER,
    accuracy      INTEGER,
    fluency       INTEGER,
    completion    INTEGER,
    report_json   TEXT,
    submitted_at  TIMESTAMP NOT NULL,
    created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted       SMALLINT  NOT NULL DEFAULT 0
);

CREATE INDEX idx_cs_assignment_recording_student ON cs_assignment_recording (assignment_id, user_id, mode);
CREATE INDEX idx_cs_assignment_recording_section ON cs_assignment_recording (section_id, user_id, mode);

CREATE TABLE cs_assignment_other
(
    id            BIGINT PRIMARY KEY,
    assignment_id BIGINT       NOT NULL,
    user_id       BIGINT       NOT NULL,
    note          VARCHAR(500) NOT NULL DEFAULT '',
    status        SMALLINT     NOT NULL DEFAULT 0,
    submitted_at  TIMESTAMP,
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted       SMALLINT     NOT NULL DEFAULT 0
);

CREATE INDEX uk_cs_assignment_other ON cs_assignment_other (assignment_id, user_id);
CREATE INDEX idx_cs_assignment_other_status ON cs_assignment_other (assignment_id, status);

CREATE TABLE cs_assignment_other_file
(
    id           BIGINT PRIMARY KEY,
    other_id     BIGINT       NOT NULL,
    file_id      VARCHAR(128) NOT NULL,
    file_name    VARCHAR(255) NOT NULL,
    content_type VARCHAR(64)  NOT NULL,
    size         BIGINT       NOT NULL,
    sort         INTEGER      NOT NULL,
    created_at   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted      SMALLINT     NOT NULL DEFAULT 0
);

CREATE INDEX idx_cs_assignment_other_file ON cs_assignment_other_file (other_id, sort);

CREATE TABLE cs_assignment_tag
(
    id            BIGINT PRIMARY KEY,
    assignment_id BIGINT      NOT NULL,
    name          VARCHAR(10) NOT NULL,
    sort          INTEGER     NOT NULL,
    created_at    TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted       SMALLINT    NOT NULL DEFAULT 0
);

CREATE INDEX uk_cs_assignment_tag ON cs_assignment_tag (assignment_id, name);

CREATE TABLE cs_assignment_week_summary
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

CREATE INDEX uk_cs_assignment_week_summary ON cs_assignment_week_summary (class_id, week_start);

CREATE TABLE cs_assignment_week_row
(
    id              BIGINT PRIMARY KEY,
    summary_id      BIGINT      NOT NULL,
    member_id       BIGINT      NOT NULL,
    display_name    VARCHAR(20) NOT NULL,
    name_sort       VARCHAR(64) NOT NULL,
    read_status     SMALLINT    NOT NULL DEFAULT 2,
    recite_status   SMALLINT    NOT NULL DEFAULT 2,
    corrections     TEXT,
    detail_snapshot TEXT,
    sort_order      INTEGER     NOT NULL,
    created_at      TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted         SMALLINT    NOT NULL DEFAULT 0
);

CREATE INDEX uk_cs_assignment_week_row ON cs_assignment_week_row (summary_id, member_id);
CREATE INDEX idx_cs_assignment_week_row ON cs_assignment_week_row (summary_id, sort_order);