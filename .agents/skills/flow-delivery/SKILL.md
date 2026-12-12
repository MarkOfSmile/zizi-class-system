---
name: flow-delivery
description: 按功能点驱动 serva 全栈本地交付：以 flow-task-assets 产出的目标设计与开发计划为输入，依次执行后端开发、APP 开发、Web 管理端开发、真实联调、文档收敛，每阶段独立过门禁；开发/联调/收敛路由至 dev-backend / dev-app / dev-ios / dev-web / test-app-fullstack / flow-docs-merge。全程纯本地，不执行提交与推送。
---

# 全栈交付（serva）

从目标设计与开发计划出发，驱动 `backend/` + `app/` + `admin-web/` 全栈交付。全程纯本地：不读写外部任务系统，不执行 git add / commit / push，产出保留工作区未提交状态。

## 输入与前置校验

仅在用户显式调用时执行。输入为功能点名、目标设计路径或开发计划路径：

1. 完整读取目标设计 `docs/设计/<子领域>/<功能>/YYYYMMDD-<功能名>.md` 与计划 `YYYYMMDD-<功能名>-计划.md`，校验计划 frontmatter `design_ref` 指向同名目标设计；缺失或无法定位时停止并提示用户，不自行补建。
2. 核对目标设计「待决策」已闭环；未闭环时停止交用户处理，AI 不替用户裁决。
3. 从目标设计识别涉及端：`backend`（`backend/serva-*`）、`app`（`app/`，Expo SDK 58 / RN 0.88）与 `admin-web`（`admin-web/`，React 19 + Vite + AntD 5）。识别范围内的端即使目录尚未创建（本功能负责新建）也按正式端处理；出现这三个之外的端或信息冲突时停止澄清。
4. 目标设计「现状探索」是本次执行索引：各阶段以其为入口直达相关文件，不重新全面探索；覆盖不足时定向补查。
5. 前置校验通过后直接进入阶段 1，单会话连续执行至完成报告，不设暂停点。

缺少输入、待决策未闭环或要求跳过必需门禁时停止。

## 端路由

| 阶段 | backend | app | admin-web |
|---|---|---|---|
| 后端开发 | `dev-backend` | 同左 | 同左 |
| APP 开发 | 不涉及 | `dev-app`（Android）/ `dev-ios`（iOS） | 不涉及 |
| Web 管理端开发 | 不涉及 | 不涉及 | `dev-web` |
| 真实联调 | 启动真实服务验证请求/响应/持久化 | `dev-ios`（默认，iOS 模拟器）；`test-app-fullstack`（Android，按需） | `dev-web` + 浏览器自动化 |
| 文档收敛 | `flow-docs-merge` | 同左 | 同左 |

只有目标设计或计划明确写明某阶段「不涉及」并给出可核对理由，才可跳过。涉及 APP 的交付必须经真实界面操作联调，不得以接口调用替代；涉及 `admin-web` 的交付必须经浏览器真实操作联调，不得以 typecheck/build/接口调用替代。

## 分工

- 本技能只有一种运行模型：实现与验证一律派单给子智能体执行，不按任务大小另设主智能体直接实现的路径；
- 主智能体按子技能规范拆工单（目标、涉及文件、验收标准、禁止项、验证命令），派给当前会话可用的通用型子智能体（具备完整工具面、可执行多步任务的同类 agent 均可，不写死具体类型；可选类型以会话内 agent 列表为准，调用 Agent 工具时省略 `subagent_type` 即使用默认通用 agent）；
- 子智能体回传原始输出与截图，主智能体亲自读 diff、关键截图与原始输出裁决门禁；
- 例外：子智能体不可用、无法调用模拟器/浏览器自动化或一次返工仍不达标时，由主智能体接手；
- 联调期间严禁修改业务代码或绕过业务改库；失败只记录现象、证据路径、日志切片与初步归因。

## 门禁总览

| 门禁 | 位置 | 通过标准 | 豁免 |
|---|---|---|---|
| G0 | 入口 | 目标设计与计划已定位、`design_ref` 正确、待决策闭环、端识别完成 | 无 |
| G1 | 后端后 | 编译、单元测试、数据库验证通过，证据可独立归因 | 纯 APP/Web 功能且计划标记后端「不涉及」 |
| G2 | APP 后 | typecheck、lint、test 通过；进入联调前完成一次成功构建与安装 | 计划标记 APP「不涉及」 |
| G2W | Web 管理端后 | typecheck、lint、test、build 通过；`preview` 冒烟可打开 | 计划标记 `admin-web`「不涉及」 |
| G3 | 联调后 | 本次真实截图/日志/接口证据通过 | 无 |
| G4 | 收敛后 | 权威设计更新、临时设计与计划删除、两级索引刷新 | 无 |

```text
G0 → 阶段1 后端 → G1 → 阶段2 APP/Web 开发 → G2（APP）/ G2W（Web）→ 阶段3 真实联调 → G3 → 阶段4 文档收敛 → G4 → 完成报告
```

阶段 2 中 APP 与 Web 管理端可并行或按计划顺序执行；只涉及其中一端时，未涉及端门禁按豁免处理。两端都涉及且都通过各自门禁后才进入阶段 3。

## 阶段 1：后端开发（G1）

按 `dev-backend` 与 `docs/规范/后端开发规范.md`、`docs/规范/后端模块架构规范.md`、`docs/规范/数据库规范.md` 完成 API、领域逻辑、持久化与结构变更。

- 现状调查以目标设计「现状探索」为入口；
- 结构变更落 `db/schema/pg/` 并在本地执行；
- 命令：`mvn -f backend/pom.xml clean test`；
- 真实接口验证：启动 PostgreSQL 与 `backend/serva-boot/target/classbuddy.jar`，用 curl 走登录与核心接口；
- 只涉及 APP/Web 的功能仅在计划明确「不涉及」时跳过。

## 阶段 2：APP 与 Web 管理端开发（G2 / G2W）

有原型时先读 `docs/需求/REQ-*/app/index.html`（APP）或对应 Web 原型资产，对照页面结构、状态与交互实现；无原型时以目标设计「前端与交互」为准。用户已授权由 Agent 判定视觉时，按规范实现并留存截图，不再等待用户确认。

### 2A APP（G2）

按 `dev-app`（Android）、`dev-ios`（iOS）与 `docs/规范/APP开发规范.md`：

- API_BASE：Android 模拟器 `http://10.0.2.2:8080`、Android 真机 `adb reverse` + `http://127.0.0.1:8080`；iOS 模拟器 `http://localhost:8080`、iOS 真机 Mac 局域网 IP；
- 命令：`cd app && npm run typecheck && npm run lint && npm test`；
- 进入阶段 3 前完成一次成功构建与安装：Android 用 `scripts/build.ps1`，iOS 用 `npm run ios`（需完整 Xcode + CocoaPods）。

### 2B Web 管理端（G2W）

按 `dev-web` 与 `docs/规范/WEB开发规范.md`：

- 工程 `admin-web/`（React 19 + Vite + TypeScript + Ant Design 5）；
- API 基础路径相对 `/api`，开发由 Vite 代理到 `http://localhost:8080`，生产由 Nginx 反代，不写后端绝对地址；
- 固定账号登录：token 存 `localStorage`，请求统一 Bearer，`302/303` 清会话回登录页；
- 命令：`cd admin-web && npm ci && npm run typecheck && npm run lint && npm test && npm run build`；
- `npm run preview` 冒烟：页面可打开、子路由刷新可回退；产物 `admin-web/dist/`。

## 阶段 3：真实联调（G3）

固定 Agent 自主联调，不询问用户联调模式。

1. 启动 PostgreSQL 与后端，健康检查 `UP`；使用独立测试库或可重置本地库，测试数据自建自清，不动开发库真实数据；
2. 按涉及端执行：
   - APP：默认在 iOS 模拟器上使用 `dev-ios` 验证；仅当需求明确要求 Android 时使用 `test-app-fullstack`。构建、安装并启动 APP，手机号+密码登录，按目标设计「验证方案」逐场景走通；
   - Web 管理端：`cd admin-web && npm run dev`，用会话可用的浏览器自动化打开 `http://localhost:5173`，固定账号登录后逐场景走通；音频等场景按 WEB 开发规范留存证据；
3. 逐场景截图、Network/接口响应、模拟器/浏览器/后端日志落 `logs/app-e2e/<ts>/` 或 `logs/web-e2e/<ts>/`；数据库核对结果一并留存；
4. 主智能体亲自读子智能体回传的关键截图与原始输出裁决，不只看文字总结。

Mock、构建成功、旧手工结果不能替代本次真实证据。联调失败按「失败回路」回到根因阶段。

## 阶段 4：文档收敛（G4）

调用 `flow-docs-merge`：

1. 核对目标设计与实际实现、验证证据一致；
2. 将 dated 目标设计增量合并到功能级权威设计（字段、规则、流程、接口全量刷新为当前现状；「现状探索」不并入）；
3. 删除 dated 目标设计、计划及空目录；
4. 刷新子领域 README 功能地图与 `docs/设计/README.md` 索引；
5. 核对 `docs/需求/README.md` 资产登记。

## 失败回路

| 失败归因 | 返回阶段 |
|---|---|
| 后端实现、编译、单测、数据库 | 阶段 1，随后重跑受影响阶段 |
| APP 实现、类型、构建 | 阶段 2A，随后重跑联调与收敛 |
| Web 管理端实现、类型、构建 | 阶段 2B，随后重跑联调与收敛 |
| 真实联调 | 回到实际根因阶段，修复后复测受影响场景 |
| 需求、契约、风险冲突 | 停止并请求用户裁决，不擅自改业务规则 |

同一根因连续 2 次失败时停止，保留证据并报告阻塞；不盲目修改或伪造通过。

## 完成报告

按功能列出：涉及端、阶段通过矩阵（含 G2W）、命令与原始输出/截图/Network 证据路径、构建产物、修复记录、设计收敛与索引变化、剩余风险与未完成事项。

**交接边界（强制）**：本技能全程不执行 git add、commit、push 或任何远端动作，产出保留工作区未提交状态；提交推送由用户明确指示后按 `docs/规范/提交推送规范.md` 执行。
