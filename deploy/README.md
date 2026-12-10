# 本地运行资产

## PostgreSQL 16

```bash
docker compose -f deploy/docker-compose.yml up -d
```

- 库 `classbuddy`，账号 `classbuddy/classbuddy`，端口 `5432`；
- 首次启动自动执行 `db/schema/pg/*.sql`；
- 数据卷 `classbuddy-pg-data`；重置：`docker compose -f deploy/docker-compose.yml down -v`。
