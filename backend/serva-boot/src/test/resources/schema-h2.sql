DROP TABLE IF EXISTS cs_note;
DROP TABLE IF EXISTS cs_user;

CREATE TABLE cs_user
(
    id         BIGINT PRIMARY KEY,
    phone      VARCHAR(20) NOT NULL,
    nickname   VARCHAR(50),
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
