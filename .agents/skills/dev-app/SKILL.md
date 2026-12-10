---
name: dev-app
description: 开发或修改 app/ 下的安卓 APP（Expo SDK 58 / React Native 0.88）：工程结构、页面与组件、手机号登录、API 地址、类型检查/Lint/Jest、Android 模拟器与真机调试及构建时使用。
---

# APP 开发（app/）

## Overview

`app/` 是 serva 的安卓客户端：Expo SDK 58 / React Native 0.88 / TypeScript，包名 `cn.fish.cloud.serva`，应用名 `serva`。当前示例提供手机号免密登录、笔记 CRUD 与「我的」页。开发以真实后端契约、现有页面模式与 Android 运行结果为依据。

## 工程结构

```text
app/
├── app.json                 # 应用名、包名、竖屏、图标、插件
├── package.json             # 依赖与 typecheck / lint / test
├── src/
│   ├── app/                 # Expo Router 路由：_layout、login、(tabs)、notes
│   ├── api/                 # client、auth、notes、types
│   ├── components/
│   │   ├── base/            # 基座组件
│   │   └── NoteForm.tsx
│   ├── session/             # 登录态持久化与会话上下文
│   ├── ui/                  # Token、ThemeProvider、feedback、iconTones
│   └── utils/               # 格式化
└── scripts/                 # dev.ps1 / build.ps1 / generate-assets.ps1
```

- 路由文件只放 `src/app/`；组件、Hook、工具放在 `src/app/` 之外；
- `android/` 与 `ios/` 是 Expo CNG 生成物：**禁止手改**；原生行为写入 `app.json` 或 config plugin；
- 依赖统一 `npx expo install <package>`，不直接 `npm install` 原生库；
- Expo / RN API 先读 SDK 58 文档：`https://docs.expo.dev/versions/v58.0.0/`。

## API 契约

- 响应 `{code, message, traceId, data, pageParam}`；
- 成功码字符串 `"200"`；登录失效 `"302"` / `"303"`；
- Long 主键为字符串，前端类型用 `string`；
- 请求统一走 `src/api/client.ts`，自动附加 Bearer；
- 分页接口用 `requestPage<T>` 返回 `{records, pageParam}`。

## API_BASE

| 运行方式 | API_BASE | 说明 |
|---|---|---|
| Android 模拟器 | `http://10.0.2.2:8080` | 模拟器访问宿主机默认地址 |
| 真机（USB） | `http://127.0.0.1:8080` | 先 `adb reverse tcp:8080 tcp:8080` |
| 显式覆盖 | `EXPO_PUBLIC_API_BASE=<url>` | Metro 打包时注入 |

默认值在 `src/api/client.ts`。切换后重启 Metro（`-c` 清缓存）。

## 登录

- 只保留手机号免密登录：`POST /api/v1/auth/phone-login`；
- 未注册手机号自动创建账号；
- 资料 `GET /api/v1/users/me`；
- 登录态双写 SecureStore + 私有 JSON，启动恢复后再渲染受保护页面；
- 登录失效由 `setUnauthorizedHandler` 统一清会话并跳登录页。

## 命令

```bash
cd app
npm install
npm run typecheck     # tsc --noEmit
npm run lint          # expo lint
npm test              # jest --runInBand
```

安卓调试与构建：

```powershell
.\scripts\dev.ps1                                   # 端口转发 + Metro
.\scripts\dev.ps1 -ApiBase http://10.0.2.2:8080
.\scripts\build.ps1 -Profile debug -Abi x86_64 -Install
.\scripts\build.ps1 -Profile release -Abi arm64-v8a
```

- 模拟器 ABI `x86_64`，真机 `arm64-v8a`；
- `build.ps1` 生成 `android/` 并把 APK 拷到 `app/dist/`；
- 图标由 `scripts/generate-assets.ps1` 生成，可替换为正式素材。

## Android 模拟器与真机

1. 启动模拟器（Android Studio Device Manager 或 `emulator -avd <name>`），确认 `adb devices` 状态为 `device`；
2. 安装并启动：Debug 包配合 Metro；`-Install` 安装到目标设备；
3. 运行验证以应用内真实操作与 logcat 为准，不以构建/类型检查代替；
4. 模拟器自动化可用 android-emulator MCP（`android-dev` 技能）执行安装、启动、截图与 UI 操作；不可用时报告环境阻塞并说明所需设备。

## Workflow

1. **界定改动**：确认目标页面/组件、接口与交互；有原型时先读 `docs/需求/REQ-*/app/index.html`；
2. **调查现状**：读 `src/app` 对应页面、组件、API 封装与类型，核对后端 Controller/DTO；
3. **最小实现**：沿用 Token、基座组件与页面模式；新增依赖用 `npx expo install`；
4. **增量验证**：typecheck、lint、test 全通过；界面改动在模拟器/真机实际操作；
5. **交付**：说明页面行为、接口变化、验证命令、验证设备与未覆盖项。

## Completion Gate

- `npm run typecheck`、`npm run lint`、`npm test` 通过（保留原始输出）；
- 涉及登录时只走手机号登录；
- API_BASE 指向正确（模拟器 `10.0.2.2:8080`，真机 `127.0.0.1:8080` + `adb reverse`）；
- 界面改动在 Android 模拟器或真机实际操作验证，留存截图/logcat；
- 未手改 `android/` 或 `ios/`；
- 新增依赖已用 `npx expo install` 并更新 `package-lock.json`。

## Common Mistakes

| 错误 | 正确处理 |
|---|---|
| 直接 `npm install` 原生库导致版本不兼容 | 用 `npx expo install` |
| 手改 `android/` 生成工程 | 改 `app.json` 或 config plugin，必要时 `expo prebuild` |
| 凭记忆使用 Expo/RN API | 读 SDK 58 文档 |
| 模拟器用 `127.0.0.1` 访问后端 | 模拟器用 `10.0.2.2`；真机用 `adb reverse` |
| 用 `Number(id)` 处理雪花 id | 保持字符串 |
| 页面里硬编码颜色 | 用 `useTheme()` Token |
| 以类型检查/构建成功证明界面可用 | 在模拟器/真机实际操作并留证 |
