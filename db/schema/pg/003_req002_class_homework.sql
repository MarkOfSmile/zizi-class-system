-- class-system（classbuddy 库）REQ-002 班级朗读作业结构增量（PostgreSQL 16）
-- 说明：脚本可重复执行；应用启动不自动执行结构迁移，需在目标库手动执行本脚本。
-- 内容：cs_user 增加老师标记；新增班级、成员、作业、任务结果、书写与周汇总表。

-- ---------------------------------------------------------------------------
-- 用户：老师标记
-- ---------------------------------------------------------------------------
ALTER TABLE cs_user
    ADD COLUMN IF NOT EXISTS is_teacher SMALLINT NOT NULL DEFAULT 0;

COMMENT ON COLUMN cs_user.is_teacher IS '是否老师：0 否，1 是（由后台指定）';

-- ---------------------------------------------------------------------------
-- 班级
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS cs_class
(
    id          BIGINT PRIMARY KEY,
    teacher_id  BIGINT      NOT NULL,
    name        VARCHAR(20) NOT NULL,
    invite_code VARCHAR(16) NOT NULL,
    created_at  TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted     SMALLINT    NOT NULL DEFAULT 0
);

COMMENT ON TABLE cs_class IS '班级表';
COMMENT ON COLUMN cs_class.id IS '主键（雪花算法）';
COMMENT ON COLUMN cs_class.teacher_id IS '创建老师用户 id';
COMMENT ON COLUMN cs_class.name IS '班级名称（同一老师下唯一）';
COMMENT ON COLUMN cs_class.invite_code IS '邀请码（全局唯一，重新生成后旧码失效）';
COMMENT ON COLUMN cs_class.deleted IS '逻辑删除：0 正常，1 删除';

CREATE UNIQUE INDEX IF NOT EXISTS uk_cs_class_teacher_name
    ON cs_class (teacher_id, name)
    WHERE deleted = 0;

CREATE UNIQUE INDEX IF NOT EXISTS uk_cs_class_invite_code
    ON cs_class (invite_code)
    WHERE deleted = 0;

CREATE INDEX IF NOT EXISTS idx_cs_class_teacher
    ON cs_class (teacher_id)
    WHERE deleted = 0;

-- ---------------------------------------------------------------------------
-- 班级成员
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS cs_class_member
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

COMMENT ON TABLE cs_class_member IS '班级成员表（含待加入占位）';
COMMENT ON COLUMN cs_class_member.id IS '主键（雪花算法）';
COMMENT ON COLUMN cs_class_member.class_id IS '班级 id';
COMMENT ON COLUMN cs_class_member.user_id IS '学生用户 id；待加入占位为空';
COMMENT ON COLUMN cs_class_member.display_name IS '班内显示姓名';
COMMENT ON COLUMN cs_class_member.name_sort IS '姓名排序键（中文拼音、英文小写、去空格）';
COMMENT ON COLUMN cs_class_member.joined IS '是否已加入：0 待加入，1 已加入';
COMMENT ON COLUMN cs_class_member.joined_at IS '加入时间；待加入为空';
COMMENT ON COLUMN cs_class_member.deleted IS '逻辑删除：0 正常，1 删除';

CREATE UNIQUE INDEX IF NOT EXISTS uk_cs_class_member_user
    ON cs_class_member (class_id, user_id)
    WHERE deleted = 0 AND user_id IS NOT NULL;

CREATE INDEX IF NOT EXISTS idx_cs_class_member_class
    ON cs_class_member (class_id, joined)
    WHERE deleted = 0;

CREATE INDEX IF NOT EXISTS idx_cs_class_member_user
    ON cs_class_member (user_id)
    WHERE deleted = 0;

-- ---------------------------------------------------------------------------
-- 作业
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS cs_homework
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

COMMENT ON TABLE cs_homework IS '班级作业表';
COMMENT ON COLUMN cs_homework.id IS '主键（雪花算法）';
COMMENT ON COLUMN cs_homework.teacher_id IS '发布老师用户 id';
COMMENT ON COLUMN cs_homework.title IS '作业名称（按发布日期自动生成，同天重名加序号）';
COMMENT ON COLUMN cs_homework.writing_requirement IS '书写要求';
COMMENT ON COLUMN cs_homework.due_at IS '截止时间';
COMMENT ON COLUMN cs_homework.published_at IS '发布时间（周汇总归属依据）';
COMMENT ON COLUMN cs_homework.lesson_version IS '课文列表版本，列表变化时 +1';
COMMENT ON COLUMN cs_homework.deleted IS '逻辑删除：0 正常，1 删除（本期不提供删除作业）';

CREATE INDEX IF NOT EXISTS idx_cs_homework_teacher_time
    ON cs_homework (teacher_id, published_at DESC)
    WHERE deleted = 0;

CREATE INDEX IF NOT EXISTS idx_cs_homework_published
    ON cs_homework (published_at)
    WHERE deleted = 0;

-- ---------------------------------------------------------------------------
-- 作业目标班级
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS cs_homework_class
(
    id          BIGINT PRIMARY KEY,
    homework_id BIGINT    NOT NULL,
    class_id    BIGINT    NOT NULL,
    created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted     SMALLINT  NOT NULL DEFAULT 0
);

COMMENT ON TABLE cs_homework_class IS '作业目标班级表（多班独立统计）';
COMMENT ON COLUMN cs_homework_class.id IS '主键（雪花算法）';
COMMENT ON COLUMN cs_homework_class.homework_id IS '作业 id';
COMMENT ON COLUMN cs_homework_class.class_id IS '目标班级 id';
COMMENT ON COLUMN cs_homework_class.deleted IS '逻辑删除：0 正常，1 删除';

CREATE UNIQUE INDEX IF NOT EXISTS uk_cs_homework_class
    ON cs_homework_class (homework_id, class_id)
    WHERE deleted = 0;

CREATE INDEX IF NOT EXISTS idx_cs_homework_class_class
    ON cs_homework_class (class_id, homework_id)
    WHERE deleted = 0;

-- ---------------------------------------------------------------------------
-- 作业课文快照
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS cs_homework_lesson
(
    id                 BIGINT PRIMARY KEY,
    homework_id        BIGINT       NOT NULL,
    lesson_id          BIGINT,
    textbook_name      VARCHAR(20)  NOT NULL,
    unit_name          VARCHAR(50)  NOT NULL,
    lesson_title       VARCHAR(50)  NOT NULL,
    sort               INTEGER      NOT NULL,
    audio_file_id      VARCHAR(128),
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

COMMENT ON TABLE cs_homework_lesson IS '作业课文快照表（发布/修改时冻结，音频复制为作业副本）';
COMMENT ON COLUMN cs_homework_lesson.id IS '主键（雪花算法）';
COMMENT ON COLUMN cs_homework_lesson.homework_id IS '作业 id';
COMMENT ON COLUMN cs_homework_lesson.lesson_id IS '原课文 id（教材删除后仍保留引用）';
COMMENT ON COLUMN cs_homework_lesson.textbook_name IS '快照课本名称';
COMMENT ON COLUMN cs_homework_lesson.unit_name IS '快照单元名称';
COMMENT ON COLUMN cs_homework_lesson.lesson_title IS '快照课文标题';
COMMENT ON COLUMN cs_homework_lesson.sort IS '作业内顺序（作业课文总数 1~20，整数位）';
COMMENT ON COLUMN cs_homework_lesson.audio_file_id IS '作业音频副本文件 id';
COMMENT ON COLUMN cs_homework_lesson.audio_file_name IS '音频原始文件名';
COMMENT ON COLUMN cs_homework_lesson.audio_content_type IS '音频 Content-Type';
COMMENT ON COLUMN cs_homework_lesson.audio_size IS '音频大小（字节）';
COMMENT ON COLUMN cs_homework_lesson.audio_duration_ms IS '音频时长（毫秒）';
COMMENT ON COLUMN cs_homework_lesson.audio_ready IS '音频是否可听听：0 否，1 是';
COMMENT ON COLUMN cs_homework_lesson.sentence_snapshot IS '句子快照（JSON 数组文本）';
COMMENT ON COLUMN cs_homework_lesson.deleted IS '逻辑删除：0 正常，1 删除';

CREATE UNIQUE INDEX IF NOT EXISTS uk_cs_homework_lesson_sort
    ON cs_homework_lesson (homework_id, sort)
    WHERE deleted = 0;

CREATE INDEX IF NOT EXISTS idx_cs_homework_lesson_homework
    ON cs_homework_lesson (homework_id)
    WHERE deleted = 0;

-- ---------------------------------------------------------------------------
-- 听/读/背任务状态
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS cs_homework_task_status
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

COMMENT ON TABLE cs_homework_task_status IS '作业听/读/背任务状态表';
COMMENT ON COLUMN cs_homework_task_status.task_type IS '任务类型：1 听，2 读，3 背';
COMMENT ON COLUMN cs_homework_task_status.status IS '状态：0 未开始，1 进行中，2 已完成/已提交';
COMMENT ON COLUMN cs_homework_task_status.submitted_version IS '读/背提交时的课文版本';
COMMENT ON COLUMN cs_homework_task_status.submitted_at IS '完成/提交时间';

CREATE UNIQUE INDEX IF NOT EXISTS uk_cs_homework_task
    ON cs_homework_task_status (homework_id, user_id, task_type)
    WHERE deleted = 0;

-- ---------------------------------------------------------------------------
-- 听力进度
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS cs_homework_listen_progress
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

COMMENT ON TABLE cs_homework_listen_progress IS '作业听力进度表（只增不减）';
COMMENT ON COLUMN cs_homework_listen_progress.listened_ms IS '已听位置（毫秒，保存最大值）';
COMMENT ON COLUMN cs_homework_listen_progress.completed IS '是否听完：0 未完成，1 已完成';

CREATE UNIQUE INDEX IF NOT EXISTS uk_cs_homework_listen
    ON cs_homework_listen_progress (homework_id, user_id, homework_lesson_id)
    WHERE deleted = 0;

-- ---------------------------------------------------------------------------
-- 逐句评测结果
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS cs_homework_sentence_result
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

COMMENT ON TABLE cs_homework_sentence_result IS '作业逐句评测结果表（最近/最好一次）';
COMMENT ON COLUMN cs_homework_sentence_result.task_type IS '任务类型：2 读，3 背';
COMMENT ON COLUMN cs_homework_sentence_result.attempts IS '有效评测次数';
COMMENT ON COLUMN cs_homework_sentence_result.best_words IS '最好一次逐词结果（JSON 数组文本）';
COMMENT ON COLUMN cs_homework_sentence_result.best_problem_words IS '最好一次问题词（JSON 数组文本）';
COMMENT ON COLUMN cs_homework_sentence_result.best_problem_count IS '最好一次问题词数';
COMMENT ON COLUMN cs_homework_sentence_result.best_correct_count IS '最好一次读对词数';
COMMENT ON COLUMN cs_homework_sentence_result.last_words IS '最近一次逐词结果（JSON 数组文本）';

CREATE UNIQUE INDEX IF NOT EXISTS uk_cs_homework_sentence
    ON cs_homework_sentence_result (homework_id, user_id, task_type, homework_lesson_id, seq)
    WHERE deleted = 0;

CREATE INDEX IF NOT EXISTS idx_cs_homework_sentence_user
    ON cs_homework_sentence_result (homework_id, user_id, task_type)
    WHERE deleted = 0;

-- ---------------------------------------------------------------------------
-- 书写任务
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS cs_homework_writing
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

COMMENT ON TABLE cs_homework_writing IS '作业书写任务表';
COMMENT ON COLUMN cs_homework_writing.status IS '状态：0 未提交，1 待批改，2 已通过，3 未通过';
COMMENT ON COLUMN cs_homework_writing.graded_by IS '批改老师用户 id';

CREATE UNIQUE INDEX IF NOT EXISTS uk_cs_homework_writing
    ON cs_homework_writing (homework_id, user_id)
    WHERE deleted = 0;

-- ---------------------------------------------------------------------------
-- 书写照片
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS cs_homework_writing_photo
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

COMMENT ON TABLE cs_homework_writing_photo IS '作业书写照片表（照片文件不公开，按归属鉴权读取）';

CREATE INDEX IF NOT EXISTS idx_cs_homework_writing_photo
    ON cs_homework_writing_photo (writing_id, sort)
    WHERE deleted = 0;

-- ---------------------------------------------------------------------------
-- 周汇总
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS cs_weekly_summary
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

COMMENT ON TABLE cs_weekly_summary IS '班级周汇总表（按班级+自然周唯一）';
COMMENT ON COLUMN cs_weekly_summary.week_start IS '周一日期';
COMMENT ON COLUMN cs_weekly_summary.week_end IS '周日日期';
COMMENT ON COLUMN cs_weekly_summary.status IS '状态：0 更新中，1 已定稿';
COMMENT ON COLUMN cs_weekly_summary.lesson_names IS '本周课文名称（JSON 数组文本）';
COMMENT ON COLUMN cs_weekly_summary.generated_at IS '首次生成时间';
COMMENT ON COLUMN cs_weekly_summary.finalized_at IS '定稿时间';

CREATE UNIQUE INDEX IF NOT EXISTS uk_cs_weekly_summary
    ON cs_weekly_summary (class_id, week_start)
    WHERE deleted = 0;

CREATE INDEX IF NOT EXISTS idx_cs_weekly_summary_class
    ON cs_weekly_summary (class_id, week_start DESC)
    WHERE deleted = 0;

-- ---------------------------------------------------------------------------
-- 周汇总学生行
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS cs_weekly_summary_row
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

COMMENT ON TABLE cs_weekly_summary_row IS '周汇总学生行（听/读/背定稿快照）';
COMMENT ON COLUMN cs_weekly_summary_row.listen_status IS '听：1 ✓，0 ×，2 —';
COMMENT ON COLUMN cs_weekly_summary_row.read_status IS '读：1 ✓，0 ×，2 —';
COMMENT ON COLUMN cs_weekly_summary_row.recite_status IS '背：1 ✓，0 ×，2 —';
COMMENT ON COLUMN cs_weekly_summary_row.corrections IS '纠正内容（JSON 数组文本）';
COMMENT ON COLUMN cs_weekly_summary_row.detail_snapshot IS '听/读/背详情快照（JSON 文本；写实时查询）';

CREATE UNIQUE INDEX IF NOT EXISTS uk_cs_weekly_summary_row
    ON cs_weekly_summary_row (summary_id, member_id)
    WHERE deleted = 0;

CREATE INDEX IF NOT EXISTS idx_cs_weekly_summary_row_summary
    ON cs_weekly_summary_row (summary_id, sort_order)
    WHERE deleted = 0;

-- ---------------------------------------------------------------------------
-- 任务时间字段注释补充
-- ---------------------------------------------------------------------------
COMMENT ON COLUMN cs_homework_task_status.submitted_version IS '读/背提交时的课文版本；与当前版本不一致按未提交处理';
