# 项目约定（class-system）

class-system（班级小管家）是基于 serva 脚手架重建的「Spring Boot 后端 + Android/iOS APP」项目：后端 `backend/`（Spring Boot 3.5.7 / Java 17）+ APP `app/`（Expo SDK 58 / RN 0.88）。业务方向：班级管理、作业打卡、手写周报、语音评测。

当前分支 `rebuild/serva` 处于重建期：旧 P1（React Web + Spring Boot/MySQL）保留在 `main` 分支与 `legacy-p1` 标签，旧文档迁入 `docs/legacy/`，旧上传数据迁入 `legacy-data/`（不入 Git）。当前保留 serva 示例（手机号登录 + 笔记 CRUD + 文件）作为骨架基线，Phase 2 起逐步替换为班级业务。

结构变更先修订 `docs/规范/`。

小任务（单接口、单页面、单字段调整等）不要使用子智能体，只做必要的编译/类型检查；详细验证（视觉、交互）交给用户自己操作。

## 目录

- `backend/serva-dependencies`：依赖版本 BOM（模块名暂沿用 serva-*）。
- `backend/serva-common`：JWT、加解密、trace、`PageData`、`ErrorCode`/`BusinessException`。
- `backend/serva-starter-web`：统一响应/异常、trace、JWT 鉴权、BaseController、Long→String。
- `backend/serva-starter-mybatis`：MyBatis-Plus 分页配置。
- `backend/serva-starter-file`：本地文件存储 `ServaFile`。
- `backend/serva-infrastructure`：Entity/Mapper/Db，数据库唯一出口。
- `backend/serva-core`：core Service、DTO、Converter、错误码。
- `backend/serva-web-app`：`/api/v1/**` Controller、Request/Response。
- `backend/serva-boot`：启动类 `ClassBuddyApplication`、`@MapperScan`、`application.yml`。
- `app/`：Expo Router APP（应用名「班级小管家」，Android package / iOS bundle id `cn.fish.cloud.classbuddy`）；`android/`、`ios/` 为生成目录，不入库。
- `db/schema/pg/`：PostgreSQL 结构脚本；表前缀 `cs_`。
- `deploy/`：本地 docker-compose 等运行资产。
- `docs/规范/`：研发规范，索引见 `docs/README.md`。
- `docs/legacy/`：旧 P1 时期文档（LEARNING_REPORT_PLAN、BACKEND_REFACTOR 等），仅作历史参考。
- `legacy-data/`：旧 P1 上传数据迁移处（不入 Git）。
- `spike/data/`：Phase 1 spike 本地素材说明；raw 素材放 `spike/data/raw/`（不入 Git，需家长授权、必须匿名）。
- `.agents/skills/`：研发技能（`flow-*` / `dev-*` / `doc-*` / `dead-code`）。

## 约定

- 后端 Java 包名 `cn.fish.cloud.classbuddy`；后端分层与依赖铁律见 `docs/规范/后端模块架构规范.md`；端模块不直连 Mapper/Db，core 不知道端。
- 配置前缀：`serva.file.*`、`serva.auth.*`、`serva.example.auth.*`；敏感值用环境变量（模板见 `.env.example`）。
- 数据库固定 PostgreSQL 16，库 `classbuddy`，本地账号 `classbuddy`/`classbuddy`，schema `public`，结构脚本 `db/schema/pg/`；启动不自动迁移。
- 接口统一 `/api/v1/**`，响应 `{code,message,traceId,data,pageParam}`；成功码字符串 `"200"`；Long 主键字符串化。
- 错误码按 `docs/规范/错误码规范.md` 分段登记（14xxx 班级/学生、15xxx 教材、16xxx 作业、17xxx 打卡、18xxx 语音评测、19xxx 周报、20xxx 词典），抛 `XxxErrorCode.toException()`，Controller 不 try-catch。
- 目标登录为手机号+密码；当前 serva 示例的手机号登录在 Phase 2/3 替换；API 统一走 `app/src/api/client.ts`；颜色/间距用 `useTheme()` Token。
- iOS 构建只能在 macOS 上进行，需要完整 Xcode 与 CocoaPods；运行命令见 `docs/规范/项目运行规范.md`，iOS 开发细则见 `.agents/skills/dev-ios/SKILL.md`。
- APP 真实联调默认使用 iOS 模拟器；Android 仅在需求明确要求时使用。流程见 `docs/规范/需求与交付流程.md`。
- 文档索引：`docs/README.md`；流程：`docs/规范/需求与交付流程.md`。
- 不提交 `target/`、`node_modules/`、`dist/`、`data/`、`spike/data/raw/`、`legacy-data/`、本地配置、密钥、日志。

## 验证命令

```bash
mvn -f backend/pom.xml clean test
cd app && npm run typecheck && npm run lint && npm test
```

## 提交推送

按 `docs/规范/提交推送规范.md`：一个任务一个提交，不擅自扩大范围；推送前先 `git fetch` 确认远端无推进。
