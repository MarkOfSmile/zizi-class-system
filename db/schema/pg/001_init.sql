-- class-system（classbuddy 库）初始化脚本（PostgreSQL 16）
-- 说明：脚本可重复执行；应用启动不自动执行结构迁移，需在目标库手动执行本脚本。

CREATE TABLE IF NOT EXISTS cs_user
(
    id         BIGINT PRIMARY KEY,
    phone      VARCHAR(20) NOT NULL,
    nickname   VARCHAR(50),
    created_at TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    deleted    SMALLINT    NOT NULL DEFAULT 0
);

COMMENT ON TABLE cs_user IS '用户表';
COMMENT ON COLUMN cs_user.id IS '主键（雪花算法）';
COMMENT ON COLUMN cs_user.phone IS '手机号';
COMMENT ON COLUMN cs_user.nickname IS '昵称';
COMMENT ON COLUMN cs_user.deleted IS '逻辑删除：0 正常，1 删除';

CREATE UNIQUE INDEX IF NOT EXISTS uk_cs_user_phone
    ON cs_user (phone)
    WHERE deleted = 0;

CREATE TABLE IF NOT EXISTS cs_note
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

COMMENT ON TABLE cs_note IS '示例笔记表';
COMMENT ON COLUMN cs_note.id IS '主键（雪花算法）';
COMMENT ON COLUMN cs_note.user_id IS '所属用户 id';
COMMENT ON COLUMN cs_note.title IS '标题';
COMMENT ON COLUMN cs_note.content IS '正文';
COMMENT ON COLUMN cs_note.attachment_id IS '附件文件 id';
COMMENT ON COLUMN cs_note.deleted IS '逻辑删除：0 正常，1 删除';

CREATE INDEX IF NOT EXISTS idx_cs_note_user_created
    ON cs_note (user_id, created_at DESC)
    WHERE deleted = 0;
