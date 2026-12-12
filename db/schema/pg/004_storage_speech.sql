-- class-system（classbuddy 库）资源缓存与端侧评测结构增量（PostgreSQL 16）
-- 说明：脚本可重复执行；应用启动不自动执行结构迁移，需在目标库手动执行本脚本。
-- 内容：cs_homework_lesson 增加 audio_version 并回填存量快照，使课本练习与作业听力共用音频缓存。

ALTER TABLE cs_homework_lesson ADD COLUMN IF NOT EXISTS audio_version VARCHAR(128);

COMMENT ON COLUMN cs_homework_lesson.audio_version IS '快照对应的原课文音频版本（发布时的 audio_file_id），用于与课本共用音频缓存';

UPDATE cs_homework_lesson SET audio_version = audio_file_id
 WHERE audio_version IS NULL AND audio_file_id IS NOT NULL AND audio_file_id <> '';
