---
title: Web 管理端
type: 功能设计
status: active
requirement_assets: []
prototype_assets: []
created: 2026-12-12
updated: 2026-12-12
affected_modules: [backend, admin-web]
---

# Web 管理端 — 权威设计

## 1. 目标与范围

独立于 APP 的运营管理入口：固定账号登录后维护课本资源、用户与班级。管理端不复用 APP 手机号登录，固定账号不写入 `cs_user`，也不参与用户列表。

包含：

- 固定单一账号登录，独立 `web-admin` 令牌；
- 课本资源：课本列表/新建/编辑/删除；课文与句子编辑；示范音频上传/替换、整篇与逐句试听、毫秒级时间轴；
- 用户管理：分页搜索、查看角色与班级数、设置/取消教师标记、删除用户；
- 班级管理：全部老师班级的分页搜索、详情、改名、重新生成邀请码、删除；
- 后端 `serva-web-admin` 模块与前端 `admin-web/` 工程；
- 交付流程正式纳入 `admin-web` 端（`dev-web` 技能、G2W 门禁、浏览器联调）。

不包含：

- 作业发布/修改/批改、周汇总、学生侧页面与接口；
- 家长角色、师生绑定、班级考勤/收费；
- 管理员账号管理（设置/取消 `is_admin`、新增管理员、修改固定账号密码）；
- 班级转移、成员增删改（含占位学生）、代老师发布作业或批改；
- 教材批量导入、上下架、多版本教材、单词/段落模式；
- 用户新增、昵称/手机号修改、账号恢复；
- 管理端数据导出、操作审计、登录验证码、登录限流/锁定；
- 多管理员、多角色、菜单权限、移动端适配、国际化。

### 范围覆盖说明

REQ-001 与 REQ-002 的 PRD 写有「不新增网页管理端」。2026-12-12 用户明确要求新增 Web 管理端并选择以对话作为需求输入，本设计对该约束做范围覆盖；不修改既有 PRD，依据保留在本变更记录与 Git 历史中。

## 2. 端与模块

| 项 | 现状 |
|---|---|
| 后端模块 | `backend/serva-web-admin`，包根 `cn.fish.cloud.classbuddy.webadmin` |
| 后端入口 | `/api/v1/web-admin/**`，由独立拦截器校验 `type=web-admin` 令牌 |
| 前端工程 | `admin-web/`，React 19 + Vite + TypeScript + Ant Design 5 |
| 前端入口 | Vite dev `http://localhost:5173`，`/api` 代理到 `http://127.0.0.1:8080`；生产由 Nginx 托管并反代 |
| APP 管理端 | `app/src/app/admin/**` 与 `/api/v1/admin/**` 保留现状，本次后不再维护、不做兼容 |

依赖约束：

- `serva-web-admin` 只依赖 `serva-core` 与 `serva-starter-web`，不依赖 `serva-web-app` 或 infrastructure；
- 端与端之间不互相依赖；
- 管理端跨聚合编排在 `core/operations`，端模块只做参数转换与响应包装；
- `StreamResponseSupport` 位于 `serva-starter-web`，APP 与管理端共用。

## 3. 鉴权与配置

### 固定账号

配置前缀 `serva.web-admin`：

| 配置 | 默认值 | 说明 |
|---|---|---|
| `serva.web-admin.username` | `admin` | 固定登录账号 |
| `serva.web-admin.password` | 本地开发默认值见 `application.yml` | 生产必须用环境变量覆盖 |
| `serva.web-admin.token-expiry-seconds` | `43200` | 令牌有效期 12 小时 |
| `serva.web-admin.token-type` | `web-admin` | 令牌类型，与 APP 的 `app` 隔离 |

环境变量：`SERVA_WEB_ADMIN_USERNAME`、`SERVA_WEB_ADMIN_PASSWORD`，模板见 `.env.example`。

规则：

- 登录失败统一返回 11005「账号或密码错误」，不区分账号不存在/密码错误；
- 账号密码使用常量时间比较；
- 登录成功签发 `type=web-admin` 的 JWT；退出仅前端清 token，不做服务端黑名单；
- 固定账号不写 `cs_user`，不出现在用户列表，也不能用于 APP 登录。

### 拦截与守卫

- `WebAdminAuthConfiguration` 以独立 `TokenAuthInterceptor` 实例注册到 `/api/v1/web-admin/**`，排除 `/api/v1/web-admin/auth/login`；
- APP 侧 `serva.auth.exclude-paths` 包含 `/api/v1/web-admin/**`，两个拦截器不会同时校验同一请求；
- `WebAdminGuard.requireAdmin()` 在 Controller 入口再次确认 `AuthContext` 为 `web-admin` 类型，失败返回 303；
- 令牌请求头 `Authorization: Bearer <token>`，与 APP 共用 `serva.auth.header` / `token-prefix` / `jwt-secret`。

### 前台会话

- `localStorage` 键 `classbuddy.admin.session`，值 `{token, expiresAt, username}`；
- 应用启动校验 `expiresAt`，过期即清除；
- 请求统一带 Bearer；`302/303` 清会话并回登录页；
- 不保存密码，不把令牌写入日志。

## 4. 领域模型与数据结构

本次无 DDL，全部复用既有表与 `deleted` 逻辑删除字段。

| 对象 | 位置 | 关键字段 |
|---|---|---|
| `UserAdminRow` | infrastructure | `id`、`phone`、`nickname`、`isAdmin`、`isTeacher`、`teacherClassCount`、`studentClassCount`、`createdAt` |
| `ClassAdminRow` | infrastructure | `id`、`name`、`teacherId`、`teacherPhone`、`teacherNickname`、`inviteCode`、`memberCount`、`joinedCount`、`createdAt` |
| `ManagedUserDTO` | core/operations | 同 `UserAdminRow`，布尔化 `admin`/`teacher` |
| `ManagedClassDTO` | core/operations | 同 `ClassAdminRow` |
| `ManagedClassDetailDTO` | core/operations | 班级字段 + `members` |
| `ManagedClassMemberDTO` | core/operations | `id`、`userId`、`displayName`、`joined`、`joinedAt`、`phone`、`nickname` |
| `WebAdminAuthProperties` | serva-web-admin | 固定账号配置 |
| `WebAdminLoginDTO` | serva-web-admin | `token`、`expiresIn`、`username` |

统计口径：

- `teacherClassCount`：`cs_class` 中 `teacher_id=用户` 且 `deleted=0` 的数量；
- `studentClassCount`：`cs_class_member` 中 `user_id=用户`、`joined=1` 且 `deleted=0` 的数量；
- `memberCount`：班级未删除成员数（含占位）；
- `joinedCount`：班级 `joined=1` 且未删除成员数。

管理端列表均为一次 SQL 带出统计，避免 N+1。

## 5. 业务规则

### 用户管理

| 规则 | 说明 |
|---|---|
| 分页 | `pageNum≥1`、`1≤pageSize≤100`，非法返回 11008 |
| 搜索 | 手机号/昵称模糊匹配；关键字为空不过滤 |
| 列表范围 | 排除 `deleted=1`；管理员标记只读；教师标记可写 |
| 设置教师 | 任意未删除用户可设为老师 |
| 取消教师 | 名下未删除班级数 > 0 时返回 11007，标记不变 |
| 删除用户 | 名下未删除班级数 > 0 时返回 11007；否则逻辑删除用户与全部班级成员关系 |
| 历史数据 | 删除用户不级联物理删除朗读记录、作业结果、历史周汇总快照 |
| 停用登录 | 已删除手机号再次手机号登录返回 11006「账号已停用」，不再自动注册；不提供恢复入口 |

### 班级管理

| 规则 | 说明 |
|---|---|
| 列表范围 | 全部老师的未删除班级，按创建时间倒序 |
| 搜索 | 班级名/老师手机号/老师昵称模糊匹配；关键字为空不过滤 |
| 详情 | 返回老师、邀请码、成员（姓名、加入状态、手机号、昵称、加入时间）；占位成员手机号/昵称为空 |
| 改名 | 复用 `ClazzCoreService.rename`，传入班级实际 `teacherId`，沿用名称长度/重名校验 |
| 邀请码 | 复用 `ClazzCoreService.regenerateInviteCode`，旧码立即失效 |
| 删除 | 复用 `ClazzCoreService.delete`，传入班级实际 `teacherId` |
| 删班级联 | 逻辑删除成员、作业-班级关联、周汇总与汇总行、班级；作业主体与历史结果保留 |
| 不提供 | 转移班级、成员增删改、发布作业、批改、查看周汇总 |

### 课本资源

复用既有 core 校验与错误码：

| 规则 | 说明 |
|---|---|
| 课本 | 年级 1~6、册次 1/2；同年级册次唯一，重复返回 15002 |
| 课文 | 单元/标题/正文必填；至少 1 句、最多 300 句、单句≤500 字 |
| 课文删除 | 删除课文与句子；朗读记录保留，示范音频文件尽力删除 |
| 音频 | 仅 mp3/m4a/wav，≤20MB；转码 16kHz/16bit/单声道；自动定位逐句时间 |
| 时间轴 | 每句 `0≤start<end≤duration`；保存后重算 `audio_ready` |
| 替换音频 | 重新定位时间轴；前端二次确认 |
| 音频流 | 支持 HTTP Range 200/206/416，Bearer 鉴权，前端 fetch blob 播放 |

## 6. 状态流转

| 当前状态 | 触发 | 条件 | 目标状态 | 副作用 |
|---|---|---|---|---|
| 未登录 | 正确账号密码登录 | 配置账号匹配 | 已登录 | 保存 token 与过期时间 |
| 已登录 | token 过期或 302/303 | — | 未登录 | 清 localStorage，回登录页 |
| 已登录 | 主动退出 | — | 未登录 | 清 localStorage |
| `is_teacher=0` | 管理端设为老师 | 用户未删除 | `is_teacher=1` | APP 老师入口可见 |
| `is_teacher=1` | 取消老师 | 名下班级数=0 | `is_teacher=0` | APP 老师入口消失 |
| `is_teacher=1` | 取消老师 | 名下班级数>0 | 保持 | 返回 11007 |
| 用户未删除 | 删除用户 | 名下班级数=0 | `deleted=1` | 成员关系逻辑删除；手机号登录 11006 |
| 用户未删除 | 删除用户 | 名下班级数>0 | 保持 | 返回 11007 |
| 班级未删除 | 删除班级 | 班级存在 | `deleted=1` | 成员/作业关联/汇总逻辑删除；作业主体保留 |

## 7. 接口语义

> HTTP 契约以 `backend/serva-web-admin` Controller 源码为最终权威。统一响应 `{code,message,traceId,data,pageParam}`，成功码字符串 `"200"`，Long 主键字符串化。除登录外均要求 `Authorization: Bearer <web-admin token>`。

### 鉴权

| 方法 | 路径 | 语义 | 错误 |
|---|---|---|---|
| POST | `/api/v1/web-admin/auth/login` | 固定账号登录，入参 `{username,password}`，返回 `{token,expiresIn,username}` | 11005 |
| GET | `/api/v1/web-admin/auth/me` | 校验令牌并返回 `{username}` | 303 |

### 课本资源

| 方法 | 路径 | 语义 |
|---|---|---|
| GET | `/api/v1/web-admin/textbooks` | 全部课本（含单元数/课文数） |
| POST | `/api/v1/web-admin/textbooks` | 新建课本，入参 `{grade,semester}` |
| GET | `/api/v1/web-admin/textbooks/{id}` | 课本详情 + 课文摘要列表 |
| PUT | `/api/v1/web-admin/textbooks/{id}` | 修改年级/册次 |
| DELETE | `/api/v1/web-admin/textbooks/{id}` | 删除课本及课文/句子 |
| POST | `/api/v1/web-admin/textbooks/{textbookId}/lessons` | 新建课文，入参 `{unitName,title,content,sentences}` |
| GET | `/api/v1/web-admin/lessons/{id}` | 管理端课文详情（含句子与音频元数据） |
| PUT | `/api/v1/web-admin/lessons/{id}` | 修改课文与句子 |
| DELETE | `/api/v1/web-admin/lessons/{id}` | 删除课文与句子 |
| POST | `/api/v1/web-admin/lessons/{id}/audio` | multipart `audio` 上传/替换，返回课文详情 + `estimatedCount` |
| PUT | `/api/v1/web-admin/lessons/{id}/audio/timings` | 保存逐句时间轴 `{timings:[{sentenceId,startMs,endMs}]}` |
| GET | `/api/v1/web-admin/lessons/{id}/audio` | 示范音频流，支持 Range 200/206/416 |

### 用户管理

| 方法 | 路径 | 语义 |
|---|---|---|
| GET | `/api/v1/web-admin/users?keyword=&pageNum=&pageSize=` | 用户分页列表 |
| PUT | `/api/v1/web-admin/users/{id}/teacher` | 设置/取消教师标记，入参 `{teacher:boolean}`；取消且有班级返回 11007 |
| DELETE | `/api/v1/web-admin/users/{id}` | 删除用户；有班级返回 11007 |

### 班级管理

| 方法 | 路径 | 语义 |
|---|---|---|
| GET | `/api/v1/web-admin/classes?keyword=&pageNum=&pageSize=` | 全部班级分页 |
| GET | `/api/v1/web-admin/classes/{id}` | 班级详情 + 成员列表 |
| PUT | `/api/v1/web-admin/classes/{id}` | 修改班级名称 |
| POST | `/api/v1/web-admin/classes/{id}/invite-code` | 重新生成邀请码 |
| DELETE | `/api/v1/web-admin/classes/{id}` | 删除班级 |

## 8. 核心流程

### 登录与管理端请求

```mermaid
sequenceDiagram
  participant B as 浏览器 admin-web
  participant C as WebAdminAuthController
  participant S as WebAdminAuthService
  participant I as WebAdminTokenAuthInterceptor
  participant G as WebAdminGuard
  participant D as core/DB
  B->>C: POST /api/v1/web-admin/auth/login
  C->>S: 校验配置账号密码（常量时间）
  S-->>C: JWT(type=web-admin, 12h)
  C-->>B: {token,expiresIn,username}
  B->>I: GET /api/v1/web-admin/users + Bearer
  I->>I: 校验 JWT 类型并写 AuthContext
  I->>G: 请求进入 Controller
  G->>D: 调 core Service
  D-->>B: 统一 ResponseResult
```

### 用户教师标记与删除

```mermaid
flowchart TD
  A[提交教师标记/删除] --> B{用户存在且未删除?}
  B -- 否 --> E[11002 用户不存在]
  B -- 是 --> C{取消教师标记或删除?}
  C -- 否 --> D[更新 is_teacher=1]
  C -- 是 --> F{名下班级数 > 0?}
  F -- 是 --> G[11007 请先删除班级]
  F -- 否 --> H[逻辑删除用户]
  H --> I[逻辑删除全部班级成员关系]
  I --> J[历史朗读/作业结果保留]
  J --> K[同一手机号再登录返回 11006]
```

### 删除班级

```mermaid
flowchart TD
  A[管理端删除班级] --> B[按 classId 查班级]
  B --> C{存在?}
  C -- 否 --> D[14001 班级不存在]
  C -- 是 --> E[取班级 teacher_id]
  E --> F[ClazzCoreService.delete teacherId,classId]
  F --> G[逻辑删除成员/作业-班级关联/周汇总/班级]
  G --> H[作业主体与历史结果保留]
```

### 音频上传与时间轴

```mermaid
flowchart TD
  A[选择音频] --> B{格式/大小合法?}
  B -- 否 --> C[提示仅 mp3/m4a/wav ≤20MB]
  B -- 是 --> D{已有音频?}
  D -- 是 --> E[二次确认替换]
  D -- 否 --> F[上传]
  E --> F
  F --> G[转码 16k WAV / 自动定位]
  G --> H[返回 estimatedCount 与逐句时间]
  H --> I[浏览器整篇/逐句试听]
  I --> J[毫秒微调并保存]
  J --> K[重算 audio_ready]
```

## 9. 数据模型与查询

- 无表/列/索引新增；使用 `cs_user`、`cs_class`、`cs_class_member`、`cs_textbook`、`cs_lesson`、`cs_lesson_sentence`。
- 用户管理分页：一次查询带出用户字段与两个子查询统计；关键字为空时用 `CAST(? AS VARCHAR) IS NULL` 提供类型上下文，兼容 PostgreSQL。
- 班级管理分页：`cs_class` join `cs_user`（老师未删除），带出老师手机号/昵称与成员统计。
- 用户删除：`UserDb.remove` 逻辑删除用户；`ClassMemberDb.removeByUserId` 逻辑删除成员关系；均在 `TransactionTemplate` 中执行。
- 班级管理写操作：先按 `classId` 查班级取实际 `teacherId`，再调用既有 `ClazzCoreService`，不新增绕过归属校验的 core 方法。
- 所有列表排除 `deleted=1`；已删除手机号查询使用显式 SQL，绕过 MyBatis-Plus 逻辑删除过滤。

## 10. 错误码

| 码 | 含义 | 来源 |
|---|---|---|
| 11005 | 账号或密码错误 | `UserErrorCode.LOGIN_FAILED` |
| 11006 | 账号已停用 | `UserErrorCode.ACCOUNT_DISABLED` |
| 11007 | 该用户名下有班级，请先删除班级 | `UserErrorCode.HAS_CLASSES` |
| 11008 | 分页参数不合法 | `UserErrorCode.PAGE_INVALID` |
| 11002 | 用户不存在 | `ExampleErrorCode.USER_NOT_FOUND` |
| 14001 | 班级不存在或无权访问 | `ClassErrorCode.CLASS_NOT_FOUND` |
| 14002/14003/14006 | 班级名称/重名/邀请码校验 | `ClassErrorCode` |
| 150xx | 课本/课文/音频/时间轴校验 | `TextbookErrorCode` |

新增错误码已登记在 `docs/规范/错误码规范.md` 11xxx 段。

## 11. 前端与交互

### 路由

| 路径 | 页面 | 说明 |
|---|---|---|
| `/login` | 登录 | 固定账号；已登录访问跳 `/textbooks` |
| `/textbooks` | 课本列表 | 表格、新建/编辑/删除、空态/错误态 |
| `/textbooks/:id` | 课本详情 | 按单元分组的课文表，新建/编辑/音频/删除入口 |
| `/textbooks/:textbookId/lessons/new` | 新建课文 | 正文自动切句、句子编辑、保存 |
| `/lessons/:id` | 编辑课文 | 句子改字、合并下一句、拆分、重新切句、保存/删除 |
| `/lessons/:id/audio` | 示范音频 | 上传/替换、整篇与逐句试听、毫秒微调、保存时间轴 |
| `/users` | 用户管理 | 搜索、分页、角色标签、教师开关、删除 |
| `/classes` | 班级管理 | 搜索、分页、邀请码复制、查看/改名/删除 |
| `/classes/:id` | 班级详情 | 老师/邀请码/成员、改名、重生成邀请码、删除 |

### 工程与实现

```text
admin-web/
├── src/api/        client.ts + auth/textbooks/lessons/users/classes/types
├── src/auth/       session.ts / SessionContext / RequireAuth
├── src/layout/     AdminLayout
├── src/pages/      login / textbooks / lessons / users / classes
├── src/components/ PageHeader / RoleTag / AudioPlayer
└── src/utils/      sentence / lessonDraft / timing / audioFile / format
```

- 主题：`ConfigProvider` 主色 `#C43E0A`、圆角 8、`zhCN`；桌面端优先，1280px 宽度下完整可用；
- 状态：会话 Context + 页面局部状态，无全局状态库；
- 表格加载/空态/错误态使用 AntD `Table.loading` / `Empty` / `Alert` 重试；
- 删除、替换音频、重生成邀请码均 `Modal.confirm` 二次确认，文案写明影响；
- 课本/课文表单使用 Modal + Form；Modal 使用 `forceRender` 保证 `setFieldsValue` 在打开前生效；
- 正文切句、合并、拆分、时间轴校验、音频格式/大小校验移植自 APP 纯函数，规则一致；
- 音频通过带 Bearer 的 `fetch` 取 blob，`URL.createObjectURL` 播放，卸载时 `revokeObjectURL`；逐句试听用 `currentTime` + `timeupdate` 在 `endMs` 停止；
- 上传使用 XHR 读取进度；替换已有音频前二次确认；
- 视觉无原型，按 2026-12-12 用户授权由 Agent 按 Ant Design 规范判定。

## 12. 配置与运行

| 项 | 值 |
|---|---|
| 后端端口 | `8080` |
| 健康检查 | `GET /actuator/health` |
| Vite dev | `npm run dev`，`5173`，`/api` 代理 `127.0.0.1:8080` |
| 构建 | `npm run build`，产物 `admin-web/dist/` |
| 预览 | `npm run preview`；SPA 回退与 `/api` 反代见 `admin-web/nginx.conf.example` |
| 数据库 | PostgreSQL 16，库 `classbuddy`；联调可用独立库 `classbuddy_webtest` |
| 文件目录 | `SERVA_FILE_PATH`（默认 `./data/files`） |

## 13. 验证现状

| 层级 | 结果 |
|---|---|
| 后端单测/应用测试 | `mvn -f backend/pom.xml clean test` 通过：core 70、web-admin 8、web-app 9、boot 15 |
| 真实 PostgreSQL | 固定账号登录、用户/班级/课本/课文/音频/时间轴接口全部通过；删除/停用/邀请码/级联逻辑经 SQL 核对 |
| Web 静态门禁 | `npm ci`、typecheck、lint、27 个 Vitest 用例、build、preview 冒烟全部通过 |
| 浏览器联调 | 登录、课本 CRUD、课文切句/合并/拆分、音频上传/试听/微调/替换、用户搜索/教师标记/删除、班级搜索/详情/改名/邀请码/删除、视觉检查均通过 |
| APP 回归 | typecheck、lint（0 error）、49 个 Jest 用例通过；iOS 模拟器加载真实会话后，课本列表、课文详情、我的、我的班级正常展示 |

联调说明：本次模拟器环境无 idb/Simulator GUI，无法自动点击登录按钮；APP 侧通过真实 `phone-login` 接口取得会话并写入应用会话文件后恢复登录，完成页面回归。登录页本身已渲染验证，接口登录已在真实 PostgreSQL 与 H2 测试中覆盖。

## 14. 依赖与风险

| 类型 | 说明 | 处置 |
|---|---|---|
| 安全 | 单一固定账号、无验证码/限流/锁定；令牌 12 小时且无服务端吊销 | 仅内网/HTTPS 暴露；生产用环境变量覆盖密码；后续可加限流/审计 |
| 安全 | 管理端权限大，误操作影响大 | 删除/替换/重生成均二次确认；文案写明级联影响 |
| 不可逆 | 删除用户软删除后无恢复入口，同手机号不可重新注册 | 二次确认；历史结果保留；后续如需恢复另做需求 |
| 不可逆 | 删除班级逻辑删除成员/作业关联/周汇总，作业主体保留 | 二次确认；沿用既有语义并在文档说明 |
| 性能 | 手机号/昵称/班级名模糊搜索无法命中普通索引 | 当前规模可接受；后续按需加 trigram/搜索索引 |
| 维护 | APP 管理端保留不维护，两套界面可能分叉 | Web 为唯一持续维护入口；APP 仅应急 |
| 环境 | iOS 模拟器无 UI 自动化后端 | 页面回归改用真实接口会话 + 应用内路由验证；不伪称已自动点击登录 |

## 15. 变更记录

| 日期 | 变更 | 来源 |
|---|---|---|
| 2026-12-12 | 初版目标设计：新增 Web 管理端（固定账号、课本资源、用户、班级），正式扩展 `admin-web` 交付端 | flow-task-assets / 用户决策 |
| 2026-12-12 | 交付完成：新增 `serva-web-admin` 与 `admin-web/`；固定账号鉴权、用户/班级/课本资源接口；扩展交付流程与 WEB 规范；后端/Web/浏览器/APP 回归验证通过 | flow-delivery |
| 2026-12-12 | 修复 PostgreSQL 空关键字管理端查询参数类型错误（`CAST(? AS VARCHAR)`） | 真实联调 |
| 2026-12-12 | 修复 AntD Modal 表单 `useForm` 未连接告警（Modal 改 `forceRender`） | 浏览器联调 |
