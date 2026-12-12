-- class-system（classbuddy 库）班级协作教师结构增量（PostgreSQL 16）
-- 说明：脚本可重复执行；应用启动不自动执行结构迁移，需在目标库手动执行本脚本。
-- 内容：新增班级协作教师表；班级创建者仍保存在 cs_class.teacher_id，不在本表重复登记。

CREATE TABLE IF NOT EXISTS cs_class_teacher
(
    id         BIGINT PRIMARY KEY,
    class_id   BIGINT    NOT NULL,
    user_id    BIGINT    NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted    SMALLINT  NOT NULL DEFAULT 0
);

COMMENT ON TABLE cs_class_teacher IS '班级协作教师表（创建者以外）';
COMMENT ON COLUMN cs_class_teacher.id IS '主键（雪花算法）';
COMMENT ON COLUMN cs_class_teacher.class_id IS '班级 id';
COMMENT ON COLUMN cs_class_teacher.user_id IS '教师用户 id';
COMMENT ON COLUMN cs_class_teacher.deleted IS '逻辑删除：0 正常，1 删除';

CREATE UNIQUE INDEX IF NOT EXISTS uk_cs_class_teacher_class_user
    ON cs_class_teacher (class_id, user_id)
    WHERE deleted = 0;

CREATE INDEX IF NOT EXISTS idx_cs_class_teacher_user
    ON cs_class_teacher (user_id)
    WHERE deleted = 0;

CREATE INDEX IF NOT EXISTS idx_cs_class_teacher_class
    ON cs_class_teacher (class_id)
    WHERE deleted = 0;
