# 项目约定（class-system）

class-system（zizi英语）是基于 serva 脚手架重建的「Spring Boot 后端 + Android/iOS APP + Web 管理端」项目：后端 `backend/`（Spring Boot 3.5.7 / Java 17）+ APP `app/`（Expo SDK 58 / RN 0.88）+ Web 管理端 `admin-web/`（React 19 / Vite / Ant Design 5）。业务方向：班级管理、作业打卡、手写周报、语音评测。

当前分支 `rebuild/serva` 处于重建期：旧 P1（React Web + Spring Boot/MySQL）保留在 `main` 分支与 `legacy-p1` 标签，旧文档迁入 `docs/legacy/`，旧上传数据迁入 `legacy-data/`（不入 Git）。当前保留 serva 示例（手机号登录 + 笔记 CRUD + 文件）作为骨架基线，Phase 2 起逐步替换为班级业务。

结构变更先修订 `docs/规范/`。

小任务（单接口、单页面、单字段调整等）不要使用子智能体，只做必要的编译/类型检查；详细验证（视觉、交互）交给用户自己操作。

## 目录

- `backend/serva-dependencies`：依赖版本 BOM（模块名暂沿用 serva-*）。
- `backend/serva-common`：JWT、加解密、trace、`PageData`、`ErrorCode`/`BusinessException`。
- `backend/serva-starter-web`：统一响应/异常、trace、JWT 鉴权、BaseController、Long→String。
- `backend/serva-starter-mybatis`：MyBatis-Plus 分页配置。
- `backend/serva-starter-file`：文件存储 `ServaFile`（腾讯云 COS 为默认，本地磁盘仅自动化测试）。
- `backend/serva-infrastructure`：Entity/Mapper/Db，数据库唯一出口。
- `backend/serva-core`：core Service、DTO、Converter、错误码。
- `backend/serva-web-app`：APP 端 `/api/v1/**` Controller、Request/Response。
- `backend/serva-web-admin`：Web 管理端 `/api/v1/web-admin/**` 固定账号鉴权、管理端 Controller/Request/Response。
- `backend/serva-boot`：启动类 `ClassBuddyApplication`、`@MapperScan`、`application.yml`。
- `app/`：Expo Router APP（应用名「zizi英语」，Android package / iOS bundle id `cn.fish.cloud.classbuddy`）；`android/`、`ios/` 为生成目录，不入库；本地原生模块放 `app/modules/`。
- `admin-web/`：React 19 + Vite + TypeScript + Ant Design 5 Web 管理端；`dist/`、`node_modules/` 不入库。
- `db/schema/pg/`：PostgreSQL 结构脚本；表前缀 `cs_`。
- `docs/规范/`：研发规范，索引见 `docs/README.md`。
- `docs/legacy/`：旧 P1 时期文档（LEARNING_REPORT_PLAN、BACKEND_REFACTOR 等），仅作历史参考。
- `legacy-data/`：旧 P1 上传数据迁移处（不入 Git）。
- `spike/data/`：Phase 1 spike 本地素材说明；raw 素材放 `spike/data/raw/`（不入 Git，需家长授权、必须匿名）。
- `.agents/skills/`：研发技能（`prd-writing` / `flow`（含 `flow-*` 子技能）/ `dev-*` / `doc-*`）。

## 约定

- 后端 Java 包名 `cn.fish.cloud.classbuddy`；后端分层与依赖铁律见 `docs/规范/后端模块架构规范.md`；端模块不直连 Mapper/Db，core 不知道端。
- 配置前缀：`serva.file.*`、`serva.auth.*`、`serva.example.auth.*`、`serva.speech.*`、`serva.web-admin.*`；敏感值用环境变量（模板见 `.env.example`）。
- 数据库固定 PostgreSQL 16，直接安装在本机（不使用 Docker），库 `classbuddy`，本地账号 `classbuddy`/`classbuddy`，schema `public`，结构脚本 `db/schema/pg/`；启动不自动迁移，按序号用 `psql` 手动执行。
- 接口统一 `/api/v1/**`，响应 `{code,message,traceId,data,pageParam}`；成功码字符串 `"200"`；Long 主键字符串化。
- 文件一律客户端直传对象存储（申请登记凭证 → `PUT` 预签名地址 → 登记），读取走带时效的签名直链；服务器不接收、不中转文件，不写 multipart 接口。见 `docs/规范/文件存储规范.md`。
- 本地开发、联调与验收统一使用真实腾讯云 COS 与真实腾讯云口语评测（SOE）；`defaultFile` 本地磁盘与 `serva.speech.provider=mock` 只在自动化测试 profile 使用，不作为本地手工联调的降级选项。
- 错误码按 `docs/规范/错误码规范.md` 分段登记（11xxx 用户/认证、13xxx 文件、14xxx 班级/学生、15xxx 教材、16xxx 作业、17xxx 打卡、18xxx 语音评测、19xxx 周报、20xxx 词典），抛 `XxxErrorCode.toException()`，Controller 不 try-catch。
- APP 登录为手机号登录；未注册手机号首次登录自动创建学生账号；API 统一走 `app/src/api/client.ts`；颜色/间距用 `useTheme()` Token。
- 朗读评测在 iOS 端完成（本地原生模块 `app/modules/classbuddy-speech`，录音只发往腾讯云），结果上报服务器解析；Android 上跟读与读/背评测不可用。后端 `serva.speech.provider` 默认 `tencent`，本地开发与联调必须使用真实腾讯凭证；`mock` 仅自动化测试 profile 使用。
- Web 管理端只走 `/api/v1/web-admin/**`，固定账号登录（配置 `serva.web-admin.*`，不写 `cs_user`），令牌存 `localStorage`；API 统一走 `admin-web/src/api/client.ts`，基础路径相对 `/api`。
- 用户首次手机号登录默认为学生，教师身份只在 Web 管理端升级；APP 不提供管理功能（无课本/用户管理入口）。班级创建者可拉学生/教师、维护班级设置；协作教师及创建者均可批改本班作业。
- iOS 构建只能在 macOS 上进行，需要完整 Xcode 与 CocoaPods；运行命令见 `docs/规范/项目运行规范.md`，iOS 开发细则见 `.agents/skills/dev-ios/SKILL.md`。
- APP 真实联调默认使用 iOS 模拟器；Android 仅在需求明确要求时使用。Web 管理端联调使用 Vite dev server + 浏览器自动化。流程见 `docs/规范/需求与交付流程.md`。
- 文档索引：`docs/README.md`；流程：`docs/规范/需求与交付流程.md`。
- 不提交 `target/`、`node_modules/`、`dist/`、`data/`、`spike/data/raw/`、`legacy-data/`、本地配置、密钥、日志。

## 验证命令

```bash
mvn -f backend/pom.xml clean test
(cd app && npm run typecheck && npm run lint && npm test)
(cd admin-web && npm run typecheck && npm run lint && npm test && npm run build)
```

## 提交推送

按 `docs/规范/提交推送规范.md`：一个任务一个提交，不擅自扩大范围；推送前先 `git fetch` 确认远端无推进。
