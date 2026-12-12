---
name: dev-backend
description: serva 后端功能开发（backend/serva-*）：按分层模块实现 API、领域逻辑、持久化、鉴权与文件能力，执行编译、单元测试与接口验证时使用。
---

# serva 后端开发

## Overview

`backend/` 是 Spring Boot 3.5.7 / Java 17 的分层模块化单体，负责 `/api/v1/**` APP 端接口。开发以目标设计/权威设计、现有分层与真实代码为准；先定位改动层级，再最小实现，最后用编译、单测与真实接口验证。

## 模块与依赖

| 模块 | 职责 | 允许依赖 |
|---|---|---|
| `serva-common` | JWT、加解密、trace、PageData、ErrorCode/BusinessException | 仅技术组件 |
| `serva-starter-web` | 统一响应/异常、trace、鉴权、BaseController、Long→String | common |
| `serva-starter-mybatis` | MyBatis-Plus 分页与配置 | common |
| `serva-starter-file` | ServaFile 本地文件存储 | common |
| `serva-infrastructure` | Entity/Mapper/Db，数据库唯一出口 | common + starter-mybatis/file |
| `serva-core` | core Service、DTO、Converter、错误码 | infrastructure + common |
| `serva-web-app` | Controller、Request/Response、端 Converter | core + starter-web |
| `serva-boot` | 启动类、@MapperScan、application.yml | 全部 |

铁律：端入口不直连 Mapper/Db；core 不知道端；公共组件零业务概念。详见 `docs/规范/后端模块架构规范.md`。

## 开发前调查

1. 读目标设计或权威设计（`docs/设计/<子领域>/<功能>.md`）与开发计划；
2. 定位现有实现：Controller → core Service → Db → Mapper → 表结构；
3. 核对接口契约：路径、入参、出参、错误码、鉴权；
4. 核对表结构与索引（`db/schema/pg/`）；
5. 确认受影响测试（`src/test/java`）。

禁止凭字段名猜接口或表结构。

## 实现流程

### 新增一个业务实体

1. **表结构**：`db/schema/pg/00N_xxx.sql`，字段/索引遵循 `docs/规范/数据库规范.md`；
2. **infrastructure**：`repository/<子域>/entity/XxxEntity`、`mapper/XxxMapper`、`XxxDb`、`impl/XxxDbImpl`；
3. **core**：`XxxCoreService` + Impl、`XxxDTO`、`XxxConverter`；在 `ExampleErrorCode` 或新错误码枚举登记；
4. **web-app**：`XxxController`、`XxxRequest`、`XxxResponse`、`XxxConverter`；
5. **单测**：覆盖正常、校验失败、不存在、越权、分页边界；
6. **验证**：`mvn -f backend/pom.xml test` + 真实接口请求。

### 新增接口

- 路径 `/api/v1/<资源复数>`；`GET/POST/PUT/DELETE` 语义；
- Controller 继承 `BaseController`，只注入一个 core Service；
- 分页返回 `resultPage(PageData<Response>)`；
- 错误抛 `XxxErrorCode.toException()`，不 try-catch；
- 需要鉴权时不要加入 `serva.auth.exclude-paths`。

### 修改鉴权/公共组件

- 鉴权入口：`serva-starter-web` 的 `TokenAuthInterceptor`、`AuthContext`、`TokenAuthProperties`；
- 响应契约：`ResponseResult`、`GlobalExceptionHandler`、`BaseController`；
- 修改公共组件必须保持向后兼容，并更新 `docs/规范/后端开发规范.md`。

### 文件能力

- 业务只依赖 `FileCoreService` 或 `ServaFile`；
- 上传 `FileCoreService.upload(inputStream)`，下载 `openInputStream(fileId)`；
- 配置 `serva.file.*`，详见 `docs/规范/文件存储规范.md`。

## 命令

```bash
# 全量编译 + 单测
mvn -f backend/pom.xml clean test

# 只跑某模块
mvn -f backend/pom.xml -pl serva-core -am test

# 打包
mvn -f backend/pom.xml clean package -DskipTests

# 启动（需 PostgreSQL）
java -jar backend/serva-boot/target/serva.jar
```

接口冒烟：

```bash
TOKEN=$(curl -s -X POST http://127.0.0.1:8080/api/v1/auth/phone-login \
  -H 'Content-Type: application/json' -d '{"phone":"13800138000","password":"111111"}' \
  | python -c "import sys,json;print(json.load(sys.stdin)['data']['token'])")
curl -s http://127.0.0.1:8080/api/v1/notes -H "Authorization: Bearer $TOKEN"
```

## 完成门禁

- `mvn -f backend/pom.xml test` 通过，保留原始输出；
- 新增/修改业务逻辑有对应单测；
- 接口真实请求返回符合契约；涉及数据库时核对持久化结果；
- 数据库结构变更已落 `db/schema/pg/` 并在本地执行验证；
- 没有跨层违规（端直连 Db、core 依赖 web、公共组件出现业务概念）；
- 文档（目标设计/权威设计/规范）已同步。

## 常见错误

| 错误 | 正确处理 |
|---|---|
| Controller 写业务校验/异常捕获 | 下沉 core Service，抛 BusinessException |
| 端模块直接注入 Mapper/Db | 经 core Service |
| 使用 `@Transactional` | 用 `TransactionTemplate` 包写操作 |
| 新增 Mapper 标注 `@Mapper` | 不标注，依赖启动类 `@MapperScan` |
| 前端收到 Long 精度丢失 | 不要覆盖 Long→String 定制 |
| 新错误码随便取号 | 按错误码规范登记段位 |
| 改表不写 SQL 脚本 | 在 `db/schema/pg/` 增脚本并执行 |
| 用编译成功代替接口验证 | 启动服务做真实请求 |
