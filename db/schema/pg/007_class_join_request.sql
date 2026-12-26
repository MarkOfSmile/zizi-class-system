-- class-system（classbuddy 库）入班申请结构增量（PostgreSQL 16）
-- 说明：脚本可重复执行；应用启动不自动执行结构迁移，需在目标库手动执行本脚本。
-- 内容：新增班级入班申请表；学生搜索班级提交申请，老师同意后成为班级成员。

CREATE TABLE IF NOT EXISTS cs_class_join_request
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

COMMENT ON TABLE cs_class_join_request IS '班级入班申请表（学生申请，老师审批）';
COMMENT ON COLUMN cs_class_join_request.id IS '主键（雪花算法）';
COMMENT ON COLUMN cs_class_join_request.class_id IS '班级 id';
COMMENT ON COLUMN cs_class_join_request.user_id IS '申请学生用户 id';
COMMENT ON COLUMN cs_class_join_request.display_name IS '申请填写的班内显示姓名';
COMMENT ON COLUMN cs_class_join_request.status IS '状态：0 待处理，1 已同意，2 已拒绝';
COMMENT ON COLUMN cs_class_join_request.reviewed_by IS '审批老师用户 id';
COMMENT ON COLUMN cs_class_join_request.reviewed_at IS '审批时间';
COMMENT ON COLUMN cs_class_join_request.created_at IS '申请时间';
COMMENT ON COLUMN cs_class_join_request.updated_at IS '更新时间';
COMMENT ON COLUMN cs_class_join_request.deleted IS '逻辑删除：0 正常，1 删除';

CREATE UNIQUE INDEX IF NOT EXISTS uk_cs_class_join_request_pending
    ON cs_class_join_request (class_id, user_id)
    WHERE deleted = 0 AND status = 0;

CREATE INDEX IF NOT EXISTS idx_cs_class_join_request_class
    ON cs_class_join_request (class_id, status, created_at)
    WHERE deleted = 0;

CREATE INDEX IF NOT EXISTS idx_cs_class_join_request_user
    ON cs_class_join_request (user_id, status, created_at)
    WHERE deleted = 0;
