---
name: test-app-fullstack
description: dev-app 子技能；class-system 全栈真实联调：启动 PostgreSQL 与后端，在 Android 模拟器或真机安装并启动 APP，用手机号登录，走通笔记增删改查与「我的」页，留存截图/logcat/后端日志并按端归因缺陷时使用。
---

# 全栈真实联调（class-system）

## 目标

用本次真实运行证据验证「APP → HTTP → core → Db → PostgreSQL」全链路，而不是只验证接口或构建。默认场景：手机号登录、笔记列表、新建、编辑、删除、退出登录。

## 前置

- PostgreSQL 16：本机直接安装并已启动；首次按序号执行 `db/schema/pg/*.sql`；
- 后端：`mvn -f backend/pom.xml clean package -DskipTests`；
- Android：模拟器已启动且 `adb devices` 为 `device`，或真机已连接并开启 USB 调试；
- APP：`cd app && npm install`。

## 证据目录

所有证据落 `logs/app-e2e/<YYYYMMDD-HHmmss>/`：

```text
logs/app-e2e/20261209-110000/
├── backend.log
├── logcat.txt
├── 01-login.png
├── 02-empty-list.png
├── 03-note-created.png
├── 04-note-edited.png
├── 05-note-deleted.png
├── 06-me.png
└── summary.md
```

`logs/` 已在 `.gitignore` 中忽略。

## 执行步骤

### 1. 启动数据库与后端

```bash
# 确认本机 PostgreSQL 16 可连接；首次按序号执行 db/schema/pg/*.sql
psql "postgresql://classbuddy:classbuddy@127.0.0.1:5432/classbuddy" -c 'SELECT 1'
mvn -f backend/pom.xml clean package -DskipTests
java -jar backend/serva-boot/target/classbuddy.jar > logs/app-e2e/<ts>/backend.log 2>&1 &
```

- 健康检查：`curl -s http://127.0.0.1:8080/actuator/health` 返回 `UP`；
- 若后端已在运行，复用前确认版本与配置一致，不重复启动。

### 2. 构建并安装 APP

```powershell
cd app
.\scripts\build.ps1 -Profile debug -Abi x86_64 -Install
```

真机用 `-Abi arm64-v8a`；模拟器可用 android-emulator MCP 的安装/启动工具。

### 3. 启动 APP 与 Metro

- Debug 包需要 Metro：`npm start` 或 `.\scripts\dev.ps1`；
- 模拟器后端地址默认 `http://10.0.2.2:8080`；真机先 `adb reverse tcp:8080 tcp:8080`；
- 清 logcat：`adb logcat -c`，再开始操作。

### 4. 场景走查（逐条截图）

| 场景 | 操作 | 预期 | 证据 |
|---|---|---|---|
| 登录 | 输入 `13800138000`，点「登录 / 注册」 | 进入笔记列表 | `01-login.png` |
| 空态 | 首次账号无笔记 | 展示「还没有笔记」空态 | `02-empty-list.png` |
| 新建 | 新建笔记，标题「第一条笔记」，正文「hello serva」 | 返回列表并出现该笔记 | `03-note-created.png` |
| 详情/编辑 | 打开笔记，改标题为「第一条笔记-已编辑」，保存 | 列表显示新标题 | `04-note-edited.png` |
| 删除 | 打开笔记，右上「删除」，确认 | 列表为空态 | `05-note-deleted.png` |
| 我的 | 切到「我的」，切换深色模式，刷新资料 | 资料正确、主题切换生效 | `06-me.png` |
| 重新登录 | 退出登录，用同一手机号再登录 | 账号复用，资料一致 | 可并入 `06-me.png` |

- 使用 android-emulator MCP 的 `android_ui_tap` / `android_ui_type_text` / `android_screenshot` 等工具操作与截图；
- 每步核对界面文案与数据，不只看接口返回；
- 失败时保留当前截图、logcat 切片与后端日志时间窗。

### 5. 取证与归因

- `adb logcat -d > logs/app-e2e/<ts>/logcat.txt`；
- 后端日志保留启动与请求 traceId；关键请求可用 `curl` 复现并记录；
- 缺陷归因：
  - 界面/交互/类型 → APP；
  - 接口契约/业务规则/持久化 → 后端；
  - 环境/网络 → 记录环境事实，不直接改业务代码。

### 6. 清理

- 停止本次启动的后端进程与 Metro；
- 关闭本次启动的模拟器（复用已有模拟器时不关闭）；
- 不删除 `/data/files` 与数据库卷，除非用户明确要求；
- 不复用旧截图充当本次证据。

## 门禁

- 每个场景有本次截图/原始输出；
- 登录、新建、编辑、删除、我的页真实操作通过；
- 后端日志无未处理异常；数据库记录与界面一致；
- 类型检查/Jest/构建成功不能替代应用内真实操作；
- 联调期间未修改业务代码；发现缺陷按端归因并另行修复、复测。

## 失败处理

- 无法启动模拟器/真机、MCP 不可用：报告环境阻塞与所需设备，不以接口测试代替；
- 后端 5xx：保留 traceId 与日志，回到后端阶段定位；
- 登录 302/303：检查令牌过期与 `serva.auth.exclude-paths`；
- APP 白屏/网络失败：检查 Metro、API_BASE、`adb reverse`、后端健康。
