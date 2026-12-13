-- class-system（classbuddy 库）REQ-004 用户使用结构增量（PostgreSQL 16）
-- 说明：脚本可重复执行；应用启动不自动执行结构迁移，需在目标库手动执行本脚本。
-- 内容：新增班级作业、目标班级、板块快照、读/背录音、其它作业与附件、统计标签、周汇总与汇总行表。
-- 约定：主键 BIGINT 由应用雪花算法生成；不建外键，跨表关系由应用层校验；旧 cs_homework* 表保留为历史。

-- ---------------------------------------------------------------------------
-- 作业头
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS cs_assignment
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

COMMENT ON TABLE cs_assignment IS '班级作业头表（快照式作业，发布后不受教材内容修改影响）';
COMMENT ON COLUMN cs_assignment.id IS '主键（雪花算法）';
COMMENT ON COLUMN cs_assignment.teacher_id IS '发布老师用户 id';
COMMENT ON COLUMN cs_assignment.title IS '作业名称';
COMMENT ON COLUMN cs_assignment.read_score_line IS '读分数线（0~100）';
COMMENT ON COLUMN cs_assignment.read_valid_count IS '读有效次数（1~10，达到即完成）';
COMMENT ON COLUMN cs_assignment.recite_score_line IS '背分数线（0~100）';
COMMENT ON COLUMN cs_assignment.other_description IS '其它作业说明（0~500 字）';
COMMENT ON COLUMN cs_assignment.due_at IS '截止时间';
COMMENT ON COLUMN cs_assignment.published_at IS '发布时间（学生可见性与周汇总归属依据）';
COMMENT ON COLUMN cs_assignment.created_at IS '创建时间';
COMMENT ON COLUMN cs_assignment.updated_at IS '更新时间';
COMMENT ON COLUMN cs_assignment.deleted IS '逻辑删除：0 正常，1 删除';

CREATE INDEX IF NOT EXISTS idx_cs_assignment_teacher_time
    ON cs_assignment (teacher_id, published_at DESC)
    WHERE deleted = 0;

CREATE INDEX IF NOT EXISTS idx_cs_assignment_published
    ON cs_assignment (published_at)
    WHERE deleted = 0;

-- ---------------------------------------------------------------------------
-- 作业目标班级
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS cs_assignment_class
(
    id            BIGINT PRIMARY KEY,
    assignment_id BIGINT    NOT NULL,
    class_id      BIGINT    NOT NULL,
    created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted       SMALLINT  NOT NULL DEFAULT 0
);

COMMENT ON TABLE cs_assignment_class IS '作业目标班级表（一份作业可发布到多个班级）';
COMMENT ON COLUMN cs_assignment_class.id IS '主键（雪花算法）';
COMMENT ON COLUMN cs_assignment_class.assignment_id IS '作业 id';
COMMENT ON COLUMN cs_assignment_class.class_id IS '目标班级 id';
COMMENT ON COLUMN cs_assignment_class.created_at IS '创建时间';
COMMENT ON COLUMN cs_assignment_class.updated_at IS '更新时间';
COMMENT ON COLUMN cs_assignment_class.deleted IS '逻辑删除：0 正常，1 删除';

CREATE UNIQUE INDEX IF NOT EXISTS uk_cs_assignment_class
    ON cs_assignment_class (assignment_id, class_id)
    WHERE deleted = 0;

CREATE INDEX IF NOT EXISTS idx_cs_assignment_class_class
    ON cs_assignment_class (class_id, assignment_id)
    WHERE deleted = 0;

-- ---------------------------------------------------------------------------
-- 作业板块快照
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS cs_assignment_section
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
    box_x                   DOUBLE PRECISION NOT NULL,
    box_y                   DOUBLE PRECISION NOT NULL,
    box_w                   DOUBLE PRECISION NOT NULL,
    box_h                   DOUBLE PRECISION NOT NULL,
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

COMMENT ON TABLE cs_assignment_section IS '作业板块快照表（页图、框比例、文字、句子与音频元数据在发布时冻结）';
COMMENT ON COLUMN cs_assignment_section.id IS '主键（雪花算法）';
COMMENT ON COLUMN cs_assignment_section.assignment_id IS '作业 id';
COMMENT ON COLUMN cs_assignment_section.source_lesson_id IS '来源课文 id（教材修改后仅作追溯）';
COMMENT ON COLUMN cs_assignment_section.source_page_id IS '来源课文页 id（教材修改后仅作追溯）';
COMMENT ON COLUMN cs_assignment_section.source_section_id IS '来源板块 id（教材修改后仅作追溯）';
COMMENT ON COLUMN cs_assignment_section.sort IS '作业内板块顺序（从 1 开始）';
COMMENT ON COLUMN cs_assignment_section.textbook_name IS '快照课本名称';
COMMENT ON COLUMN cs_assignment_section.unit_name IS '快照单元名称';
COMMENT ON COLUMN cs_assignment_section.lesson_title IS '快照课文标题';
COMMENT ON COLUMN cs_assignment_section.page_no IS '快照书上页码';
COMMENT ON COLUMN cs_assignment_section.section_code IS '板块编号（A/B/C/D）';
COMMENT ON COLUMN cs_assignment_section.section_title IS '板块标题';
COMMENT ON COLUMN cs_assignment_section.box_x IS '板块框左上角 x（相对页图 0~1）';
COMMENT ON COLUMN cs_assignment_section.box_y IS '板块框左上角 y（相对页图 0~1）';
COMMENT ON COLUMN cs_assignment_section.box_w IS '板块框宽度（相对页图 0~1）';
COMMENT ON COLUMN cs_assignment_section.box_h IS '板块框高度（相对页图 0~1）';
COMMENT ON COLUMN cs_assignment_section.page_image_file_id IS '页图快照文件 id';
COMMENT ON COLUMN cs_assignment_section.page_image_content_type IS '页图 Content-Type';
COMMENT ON COLUMN cs_assignment_section.page_image_size IS '页图大小（字节）';
COMMENT ON COLUMN cs_assignment_section.page_image_width IS '页图宽度（像素）';
COMMENT ON COLUMN cs_assignment_section.page_image_height IS '页图高度（像素）';
COMMENT ON COLUMN cs_assignment_section.audio_file_id IS '板块音频快照文件 id；无音频为空';
COMMENT ON COLUMN cs_assignment_section.audio_file_name IS '板块音频原始文件名';
COMMENT ON COLUMN cs_assignment_section.audio_content_type IS '板块音频 Content-Type';
COMMENT ON COLUMN cs_assignment_section.audio_size IS '板块音频大小（字节）';
COMMENT ON COLUMN cs_assignment_section.audio_duration_ms IS '板块音频时长（毫秒）';
COMMENT ON COLUMN cs_assignment_section.text_snapshot IS '板块文字快照（空串表示无文字）';
COMMENT ON COLUMN cs_assignment_section.sentence_snapshot IS '板块句子快照（JSON 数组文本）';
COMMENT ON COLUMN cs_assignment_section.read_enabled IS '是否选读：0 否，1 是';
COMMENT ON COLUMN cs_assignment_section.recite_enabled IS '是否选背：0 否，1 是';
COMMENT ON COLUMN cs_assignment_section.created_at IS '创建时间';
COMMENT ON COLUMN cs_assignment_section.updated_at IS '更新时间';
COMMENT ON COLUMN cs_assignment_section.deleted IS '逻辑删除：0 正常，1 删除';

CREATE UNIQUE INDEX IF NOT EXISTS uk_cs_assignment_section_sort
    ON cs_assignment_section (assignment_id, sort)
    WHERE deleted = 0;

CREATE INDEX IF NOT EXISTS idx_cs_assignment_section_read
    ON cs_assignment_section (assignment_id, read_enabled)
    WHERE deleted = 0;

CREATE INDEX IF NOT EXISTS idx_cs_assignment_section_recite
    ON cs_assignment_section (assignment_id, recite_enabled)
    WHERE deleted = 0;

-- ---------------------------------------------------------------------------
-- 读/背录音结果
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS cs_assignment_recording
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

COMMENT ON TABLE cs_assignment_recording IS '作业读/背整段录音结果表（一次录音一行，保留完整报告）';
COMMENT ON COLUMN cs_assignment_recording.id IS '主键（雪花算法）';
COMMENT ON COLUMN cs_assignment_recording.assignment_id IS '作业 id';
COMMENT ON COLUMN cs_assignment_recording.user_id IS '学生用户 id';
COMMENT ON COLUMN cs_assignment_recording.section_id IS '作业板块快照 id';
COMMENT ON COLUMN cs_assignment_recording.mode IS '模式：1 读，2 背';
COMMENT ON COLUMN cs_assignment_recording.system_score IS '系统评测总分（0~100）';
COMMENT ON COLUMN cs_assignment_recording.teacher_score IS '老师修改后的总分（0~100）；为空时以系统总分为准';
COMMENT ON COLUMN cs_assignment_recording.accuracy IS '发音准确度分项得分';
COMMENT ON COLUMN cs_assignment_recording.fluency IS '流利度分项得分';
COMMENT ON COLUMN cs_assignment_recording.completion IS '完整度分项得分';
COMMENT ON COLUMN cs_assignment_recording.report_json IS '完整评测报告（JSON 文本，含逐句/逐词/音素）';
COMMENT ON COLUMN cs_assignment_recording.submitted_at IS '提交时间';
COMMENT ON COLUMN cs_assignment_recording.created_at IS '创建时间';
COMMENT ON COLUMN cs_assignment_recording.updated_at IS '更新时间';
COMMENT ON COLUMN cs_assignment_recording.deleted IS '逻辑删除：0 正常，1 删除';

CREATE INDEX IF NOT EXISTS idx_cs_assignment_recording_student
    ON cs_assignment_recording (assignment_id, user_id, mode)
    WHERE deleted = 0;

CREATE INDEX IF NOT EXISTS idx_cs_assignment_recording_section
    ON cs_assignment_recording (section_id, user_id, mode)
    WHERE deleted = 0;

-- ---------------------------------------------------------------------------
-- 其它作业提交
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS cs_assignment_other
(
    id            BIGINT PRIMARY KEY,
    assignment_id BIGINT       NOT NULL,
    user_id       BIGINT       NOT NULL,
    note          VARCHAR(500) NOT NULL DEFAULT '',
    status        SMALLINT     NOT NULL DEFAULT 0,
    manual_score  INTEGER,
    submitted_at  TIMESTAMP,
    graded_at     TIMESTAMP,
    graded_by     BIGINT,
    created_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted       SMALLINT     NOT NULL DEFAULT 0
);

COMMENT ON TABLE cs_assignment_other IS '作业其它任务提交表（图片附件与说明）';
COMMENT ON COLUMN cs_assignment_other.id IS '主键（雪花算法）';
COMMENT ON COLUMN cs_assignment_other.assignment_id IS '作业 id';
COMMENT ON COLUMN cs_assignment_other.user_id IS '学生用户 id';
COMMENT ON COLUMN cs_assignment_other.note IS '学生说明（0~500 字）';
COMMENT ON COLUMN cs_assignment_other.status IS '状态：0 未提交，1 待批改，2 通过，3 不通过';
COMMENT ON COLUMN cs_assignment_other.manual_score IS '老师人工分（0~100）';
COMMENT ON COLUMN cs_assignment_other.submitted_at IS '提交时间';
COMMENT ON COLUMN cs_assignment_other.graded_at IS '批改时间';
COMMENT ON COLUMN cs_assignment_other.graded_by IS '批改老师用户 id';
COMMENT ON COLUMN cs_assignment_other.created_at IS '创建时间';
COMMENT ON COLUMN cs_assignment_other.updated_at IS '更新时间';
COMMENT ON COLUMN cs_assignment_other.deleted IS '逻辑删除：0 正常，1 删除';

CREATE UNIQUE INDEX IF NOT EXISTS uk_cs_assignment_other
    ON cs_assignment_other (assignment_id, user_id)
    WHERE deleted = 0;

CREATE INDEX IF NOT EXISTS idx_cs_assignment_other_status
    ON cs_assignment_other (assignment_id, status)
    WHERE deleted = 0;

-- ---------------------------------------------------------------------------
-- 其它作业附件
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS cs_assignment_other_file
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

COMMENT ON TABLE cs_assignment_other_file IS '作业其它任务附件表（最多 5 份，文件按归属鉴权读取）';
COMMENT ON COLUMN cs_assignment_other_file.id IS '主键（雪花算法）';
COMMENT ON COLUMN cs_assignment_other_file.other_id IS '其它作业提交 id';
COMMENT ON COLUMN cs_assignment_other_file.file_id IS '文件 id';
COMMENT ON COLUMN cs_assignment_other_file.file_name IS '原始文件名';
COMMENT ON COLUMN cs_assignment_other_file.content_type IS 'Content-Type';
COMMENT ON COLUMN cs_assignment_other_file.size IS '文件大小（字节）';
COMMENT ON COLUMN cs_assignment_other_file.sort IS '排序（从 1 开始）';
COMMENT ON COLUMN cs_assignment_other_file.created_at IS '创建时间';
COMMENT ON COLUMN cs_assignment_other_file.updated_at IS '更新时间';
COMMENT ON COLUMN cs_assignment_other_file.deleted IS '逻辑删除：0 正常，1 删除';

CREATE INDEX IF NOT EXISTS idx_cs_assignment_other_file
    ON cs_assignment_other_file (other_id, sort)
    WHERE deleted = 0;

-- ---------------------------------------------------------------------------
-- 统计标签
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS cs_assignment_tag
(
    id            BIGINT PRIMARY KEY,
    assignment_id BIGINT      NOT NULL,
    name          VARCHAR(10) NOT NULL,
    sort          INTEGER     NOT NULL,
    created_at    TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at    TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted       SMALLINT    NOT NULL DEFAULT 0
);

COMMENT ON TABLE cs_assignment_tag IS '作业统计标签表（最多 5 个，用于其它作业报表归类）';
COMMENT ON COLUMN cs_assignment_tag.id IS '主键（雪花算法）';
COMMENT ON COLUMN cs_assignment_tag.assignment_id IS '作业 id';
COMMENT ON COLUMN cs_assignment_tag.name IS '标签名称（1~10 字）';
COMMENT ON COLUMN cs_assignment_tag.sort IS '排序（从 1 开始）';
COMMENT ON COLUMN cs_assignment_tag.created_at IS '创建时间';
COMMENT ON COLUMN cs_assignment_tag.updated_at IS '更新时间';
COMMENT ON COLUMN cs_assignment_tag.deleted IS '逻辑删除：0 正常，1 删除';

CREATE UNIQUE INDEX IF NOT EXISTS uk_cs_assignment_tag
    ON cs_assignment_tag (assignment_id, name)
    WHERE deleted = 0;

-- ---------------------------------------------------------------------------
-- 周汇总
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS cs_assignment_week_summary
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

COMMENT ON TABLE cs_assignment_week_summary IS '作业周汇总表（按班级+自然周唯一，只统计读/背）';
COMMENT ON COLUMN cs_assignment_week_summary.id IS '主键（雪花算法）';
COMMENT ON COLUMN cs_assignment_week_summary.class_id IS '班级 id';
COMMENT ON COLUMN cs_assignment_week_summary.week_start IS '周一日期';
COMMENT ON COLUMN cs_assignment_week_summary.week_end IS '周日日期';
COMMENT ON COLUMN cs_assignment_week_summary.status IS '状态：0 更新中，1 已定稿';
COMMENT ON COLUMN cs_assignment_week_summary.lesson_names IS '本周课文名称（JSON 数组文本）';
COMMENT ON COLUMN cs_assignment_week_summary.generated_at IS '首次生成时间';
COMMENT ON COLUMN cs_assignment_week_summary.finalized_at IS '定稿时间';
COMMENT ON COLUMN cs_assignment_week_summary.created_at IS '创建时间';
COMMENT ON COLUMN cs_assignment_week_summary.updated_at IS '更新时间';
COMMENT ON COLUMN cs_assignment_week_summary.deleted IS '逻辑删除：0 正常，1 删除';

CREATE UNIQUE INDEX IF NOT EXISTS uk_cs_assignment_week_summary
    ON cs_assignment_week_summary (class_id, week_start)
    WHERE deleted = 0;

-- ---------------------------------------------------------------------------
-- 周汇总学生行
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS cs_assignment_week_row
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

COMMENT ON TABLE cs_assignment_week_row IS '作业周汇总学生行（读/背定稿快照）';
COMMENT ON COLUMN cs_assignment_week_row.id IS '主键（雪花算法）';
COMMENT ON COLUMN cs_assignment_week_row.summary_id IS '周汇总 id';
COMMENT ON COLUMN cs_assignment_week_row.member_id IS '班级成员 id';
COMMENT ON COLUMN cs_assignment_week_row.display_name IS '班内显示姓名';
COMMENT ON COLUMN cs_assignment_week_row.name_sort IS '姓名排序键（中文拼音、英文小写、去空格）';
COMMENT ON COLUMN cs_assignment_week_row.read_status IS '读：1 ✓，0 ×，2 —';
COMMENT ON COLUMN cs_assignment_week_row.recite_status IS '背：1 ✓，0 ×，2 —';
COMMENT ON COLUMN cs_assignment_week_row.corrections IS '纠正内容（JSON 数组文本）';
COMMENT ON COLUMN cs_assignment_week_row.detail_snapshot IS '读/背详情快照（JSON 文本）';
COMMENT ON COLUMN cs_assignment_week_row.sort_order IS '学生行排序';
COMMENT ON COLUMN cs_assignment_week_row.created_at IS '创建时间';
COMMENT ON COLUMN cs_assignment_week_row.updated_at IS '更新时间';
COMMENT ON COLUMN cs_assignment_week_row.deleted IS '逻辑删除：0 正常，1 删除';

CREATE UNIQUE INDEX IF NOT EXISTS uk_cs_assignment_week_row
    ON cs_assignment_week_row (summary_id, member_id)
    WHERE deleted = 0;

CREATE INDEX IF NOT EXISTS idx_cs_assignment_week_row
    ON cs_assignment_week_row (summary_id, sort_order)
    WHERE deleted = 0;
