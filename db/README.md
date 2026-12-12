# 数据库资产

PostgreSQL 16 结构脚本与本地初始化说明。表设计规范见 [`docs/规范/数据库规范.md`](../docs/规范/数据库规范.md)。

## 目录

```text
db/schema/pg/
├── 001_init.sql                 示例表：cs_user、cs_note
├── 002_req001_reading.sql       朗读课本：课本/课文/句子/朗读记录、管理员标记
├── 003_req002_class_homework.sql 班级、成员、作业、任务结果、书写与周汇总
├── 004_storage_speech.sql       存储与端侧评测增量
├── 005_class_teacher.sql        班级协作教师
└── README.md                    本文件
```

## 本地初始化

本项目直接使用本机安装的 PostgreSQL 16，不使用 Docker。首次按序号执行全部脚本：

```bash
for f in db/schema/pg/*.sql; do
  psql "postgresql://classbuddy:classbuddy@127.0.0.1:5432/classbuddy" -f "$f"
done
```

已有库只补执行新增序号的脚本：

```bash
psql "postgresql://classbuddy:classbuddy@127.0.0.1:5432/classbuddy" \
  -f db/schema/pg/005_class_teacher.sql
```

## 变更约定

- 新增脚本按序号命名（`00N_xxx.sql`），不修改已发布脚本；
- 应用启动不自动执行 DDL；
- 每次变更在目标/权威设计中记录字段、索引、默认值与回滚方案。
