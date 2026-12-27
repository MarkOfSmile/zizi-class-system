-- class-system（classbuddy 库）取消其它作业老师批改环节（PostgreSQL 16）
-- 说明：脚本可重复执行；应用启动不自动执行结构迁移，需在目标库手动执行本脚本。
-- 内容：历史已批改状态归一为已提交；移除人工分、批改时间、批改老师字段；状态仅保留 0 未提交 / 1 已提交。

UPDATE cs_assignment_other
SET status = 1
WHERE status IN (2, 3);

COMMENT ON COLUMN cs_assignment_other.status IS '状态：0 未提交，1 已提交';

ALTER TABLE cs_assignment_other
    DROP COLUMN IF EXISTS manual_score;

ALTER TABLE cs_assignment_other
    DROP COLUMN IF EXISTS graded_at;

ALTER TABLE cs_assignment_other
    DROP COLUMN IF EXISTS graded_by;
