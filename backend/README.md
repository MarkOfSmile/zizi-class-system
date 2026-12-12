# class-system 后端

Spring Boot 3.5.7 / Java 17 多模块后端。模块职责、依赖矩阵与新增功能流程见 [`docs/规范/后端模块架构规范.md`](../docs/规范/后端模块架构规范.md)。

## 模块

| 模块 | 职责 |
|---|---|
| `serva-dependencies` | 依赖版本 BOM |
| `serva-common` | JWT、加解密、trace、PageData、ErrorCode/BusinessException |
| `serva-starter-web` | 统一响应/异常、trace、JWT 鉴权、BaseController、Long→String |
| `serva-starter-mybatis` | MyBatis-Plus 分页与配置 |
| `serva-starter-file` | 本地文件存储 |
| `serva-infrastructure` | Entity/Mapper/Db，数据库唯一出口 |
| `serva-core` | core Service、DTO、Converter、错误码 |
| `serva-web-app` | `/api/v1/**` Controller、Request/Response |
| `serva-boot` | 启动类、@MapperScan、application.yml |

## 运行

```bash
# 数据库（仓库根目录执行；本机 PostgreSQL 16）
for f in db/schema/pg/*.sql; do
  psql "postgresql://classbuddy:classbuddy@127.0.0.1:5432/classbuddy" -f "$f"
done

# 编译 + 单测
cd backend
mvn clean test

# 打包 + 启动
mvn clean package -DskipTests
java -jar serva-boot/target/classbuddy.jar
```

环境变量：`DB_HOST`、`DB_PORT`、`DB_NAME`、`DB_USER`、`DB_PASSWORD`、`SERVA_FILE_PATH`。

## 示例接口

见根目录 [README](../README.md#示例接口)。

## 测试

```bash
mvn -pl serva-core -am test
mvn -pl serva-core -am test -Dtest=AuthCoreServiceImplTest
```

测试规范见 [`docs/规范/后端单元测试规范.md`](../docs/规范/后端单元测试规范.md)。
