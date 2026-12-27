-- class-system（classbuddy 库）班级课本结构增量（PostgreSQL 16）
-- 说明：脚本可重复执行；应用启动不执行结构迁移，需在目标库手动执行本脚本。
-- 内容：新增班级课本关联表；管理端选择课本导入班级后，教师与学生可从班级查看课本。

CREATE TABLE IF NOT EXISTS cs_class_textbook
(
    id          BIGINT PRIMARY KEY,
    class_id    BIGINT    NOT NULL,
    textbook_id BIGINT    NOT NULL,
    created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted     SMALLINT  NOT NULL DEFAULT 0
);

COMMENT ON TABLE cs_class_textbook IS '班级课本关联表（管理端选择课本导入班级）';
COMMENT ON COLUMN cs_class_textbook.id IS '主键（雪花算法）';
COMMENT ON COLUMN cs_class_textbook.class_id IS '班级 id';
COMMENT ON COLUMN cs_class_textbook.textbook_id IS '课本 id';
COMMENT ON COLUMN cs_class_textbook.created_at IS '导入时间';
COMMENT ON COLUMN cs_class_textbook.updated_at IS '更新时间';
COMMENT ON COLUMN cs_class_textbook.deleted IS '逻辑删除：0 正常，1 删除';

CREATE UNIQUE INDEX IF NOT EXISTS uk_cs_class_textbook_class_textbook
    ON cs_class_textbook (class_id, textbook_id)
    WHERE deleted = 0;

CREATE INDEX IF NOT EXISTS idx_cs_class_textbook_class
    ON cs_class_textbook (class_id)
    WHERE deleted = 0;

CREATE INDEX IF NOT EXISTS idx_cs_class_textbook_textbook
    ON cs_class_textbook (textbook_id)
    WHERE deleted = 0;
