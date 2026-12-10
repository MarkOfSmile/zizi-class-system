-- class-system（classbuddy 库）REQ-001 朗读课本结构增量（PostgreSQL 16）
-- 说明：脚本可重复执行；应用启动不自动执行结构迁移，需在目标库手动执行本脚本。
-- 内容：cs_user 增加管理员标记；新增课本、课文、句子、朗读记录四张表与索引。

-- ---------------------------------------------------------------------------
-- 用户：管理员标记
-- ---------------------------------------------------------------------------
ALTER TABLE cs_user
    ADD COLUMN IF NOT EXISTS is_admin SMALLINT NOT NULL DEFAULT 0;

COMMENT ON COLUMN cs_user.is_admin IS '是否管理员：0 否，1 是';

-- ---------------------------------------------------------------------------
-- 课本
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS cs_textbook
(
    id         BIGINT PRIMARY KEY,
    grade      SMALLINT    NOT NULL,
    semester   SMALLINT    NOT NULL,
    name       VARCHAR(20) NOT NULL,
    created_at TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted    SMALLINT    NOT NULL DEFAULT 0
);

COMMENT ON TABLE cs_textbook IS '朗读课本表';
COMMENT ON COLUMN cs_textbook.id IS '主键（雪花算法）';
COMMENT ON COLUMN cs_textbook.grade IS '年级：1~6';
COMMENT ON COLUMN cs_textbook.semester IS '册次：1 上册，2 下册';
COMMENT ON COLUMN cs_textbook.name IS '课本名称（由年级+册次自动生成）';
COMMENT ON COLUMN cs_textbook.created_at IS '创建时间';
COMMENT ON COLUMN cs_textbook.updated_at IS '更新时间';
COMMENT ON COLUMN cs_textbook.deleted IS '逻辑删除：0 正常，1 删除';

CREATE UNIQUE INDEX IF NOT EXISTS uk_cs_textbook_grade_semester
    ON cs_textbook (grade, semester)
    WHERE deleted = 0;

-- ---------------------------------------------------------------------------
-- 课文
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS cs_lesson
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

COMMENT ON TABLE cs_lesson IS '朗读课文表';
COMMENT ON COLUMN cs_lesson.id IS '主键（雪花算法）';
COMMENT ON COLUMN cs_lesson.textbook_id IS '所属课本 id';
COMMENT ON COLUMN cs_lesson.unit_name IS '单元名称';
COMMENT ON COLUMN cs_lesson.unit_sort IS '单元排序（管理员首次录入顺序）';
COMMENT ON COLUMN cs_lesson.title IS '课文标题';
COMMENT ON COLUMN cs_lesson.content IS '英文正文';
COMMENT ON COLUMN cs_lesson.sentence_count IS '句子数量';
COMMENT ON COLUMN cs_lesson.audio_file_id IS '示范音频文件 id';
COMMENT ON COLUMN cs_lesson.audio_file_name IS '示范音频原始文件名';
COMMENT ON COLUMN cs_lesson.audio_content_type IS '示范音频 Content-Type';
COMMENT ON COLUMN cs_lesson.audio_size IS '示范音频大小（字节）';
COMMENT ON COLUMN cs_lesson.audio_duration_ms IS '示范音频时长（毫秒）';
COMMENT ON COLUMN cs_lesson.audio_uploaded_at IS '示范音频上传时间';
COMMENT ON COLUMN cs_lesson.audio_ready IS '示范音频可练标记：0 未就绪，1 已就绪（音频存在且全部句子时间非空）';
COMMENT ON COLUMN cs_lesson.created_at IS '创建时间';
COMMENT ON COLUMN cs_lesson.updated_at IS '更新时间';
COMMENT ON COLUMN cs_lesson.deleted IS '逻辑删除：0 正常，1 删除';

CREATE INDEX IF NOT EXISTS idx_cs_lesson_textbook
    ON cs_lesson (textbook_id, unit_sort, created_at)
    WHERE deleted = 0;

-- ---------------------------------------------------------------------------
-- 课文句子
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS cs_lesson_sentence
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

COMMENT ON TABLE cs_lesson_sentence IS '朗读课文句子表';
COMMENT ON COLUMN cs_lesson_sentence.id IS '主键（雪花算法）';
COMMENT ON COLUMN cs_lesson_sentence.lesson_id IS '所属课文 id';
COMMENT ON COLUMN cs_lesson_sentence.seq IS '句序（从 1 开始）';
COMMENT ON COLUMN cs_lesson_sentence.text IS '句子文本';
COMMENT ON COLUMN cs_lesson_sentence.start_ms IS '示范音频起始时间（毫秒），未定位为空';
COMMENT ON COLUMN cs_lesson_sentence.end_ms IS '示范音频结束时间（毫秒），未定位为空';
COMMENT ON COLUMN cs_lesson_sentence.created_at IS '创建时间';
COMMENT ON COLUMN cs_lesson_sentence.updated_at IS '更新时间';
COMMENT ON COLUMN cs_lesson_sentence.deleted IS '逻辑删除：0 正常，1 删除';

CREATE UNIQUE INDEX IF NOT EXISTS uk_cs_lesson_sentence_lesson_seq
    ON cs_lesson_sentence (lesson_id, seq)
    WHERE deleted = 0;

CREATE INDEX IF NOT EXISTS idx_cs_lesson_sentence_lesson
    ON cs_lesson_sentence (lesson_id, seq)
    WHERE deleted = 0;

-- ---------------------------------------------------------------------------
-- 朗读记录
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS cs_reading_record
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

COMMENT ON TABLE cs_reading_record IS '朗读练习记录表';
COMMENT ON COLUMN cs_reading_record.id IS '主键（雪花算法）';
COMMENT ON COLUMN cs_reading_record.user_id IS '练习用户 id';
COMMENT ON COLUMN cs_reading_record.lesson_id IS '课文 id（课文删除后仍保留）';
COMMENT ON COLUMN cs_reading_record.textbook_name IS '练习当时的课本名称';
COMMENT ON COLUMN cs_reading_record.unit_name IS '练习当时的单元名称';
COMMENT ON COLUMN cs_reading_record.lesson_title IS '练习当时的课文标题';
COMMENT ON COLUMN cs_reading_record.total_score IS '整篇总分（0~100）';
COMMENT ON COLUMN cs_reading_record.practiced_count IS '已练句数';
COMMENT ON COLUMN cs_reading_record.total_count IS '课文总句数';
COMMENT ON COLUMN cs_reading_record.completed IS '是否完成：0 未完成，1 已完成';
COMMENT ON COLUMN cs_reading_record.sentence_snapshot IS '句子快照（JSON 数组文本）';
COMMENT ON COLUMN cs_reading_record.practiced_at IS '练习时间';
COMMENT ON COLUMN cs_reading_record.created_at IS '创建时间';
COMMENT ON COLUMN cs_reading_record.updated_at IS '更新时间';
COMMENT ON COLUMN cs_reading_record.deleted IS '逻辑删除：0 正常，1 删除';

CREATE INDEX IF NOT EXISTS idx_cs_reading_record_user_time
    ON cs_reading_record (user_id, practiced_at DESC)
    WHERE deleted = 0;

CREATE INDEX IF NOT EXISTS idx_cs_reading_record_user_lesson
    ON cs_reading_record (user_id, lesson_id, practiced_at DESC)
    WHERE deleted = 0;