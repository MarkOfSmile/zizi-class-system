# 数据库资产

PostgreSQL 16 结构脚本与本地初始化说明。表设计规范见 [`docs/规范/数据库规范.md`](../docs/规范/数据库规范.md)。

## 目录

```text
db/schema/pg/
├── 001_init.sql     示例表：cs_user、cs_note
└── README.md        本文件
```

## 本地初始化

推荐使用 docker compose（首次启动自动执行 `db/schema/pg/*.sql`）：

```bash
docker compose -f deploy/docker-compose.yml up -d
```

已有 PostgreSQL 时：

```bash
psql "postgresql://classbuddy:classbuddy@127.0.0.1:5432/classbuddy" -f db/schema/pg/001_init.sql
```

## 变更约定

- 新增脚本按序号命名（`002_xxx.sql`），不修改已发布脚本；
- 应用启动不自动执行 DDL；
- 每次变更在目标/权威设计中记录字段、索引、默认值与回滚方案。
