# serva APP

Expo SDK 58 / React Native 0.88 / TypeScript 安卓 APP。当前示例：手机号免密登录、笔记 CRUD、我的页。

## 快速开始

```bash
npm install
npm run typecheck
npm run lint
npm test
```

## 连接后端

| 运行方式 | API_BASE |
|---|---|
| Android 模拟器 | `http://10.0.2.2:8080`（默认） |
| 真机（USB） | `http://127.0.0.1:8080`，先 `adb reverse tcp:8080 tcp:8080` |
| 覆盖 | `$env:EXPO_PUBLIC_API_BASE='http://<host>:8080'` 后重启 Metro |

## 调试与构建

```powershell
.\scripts\dev.ps1                                   # 端口转发 + Metro
.\scripts\build.ps1 -Profile debug -Abi x86_64 -Install
.\scripts\build.ps1 -Profile release -Abi arm64-v8a
```

- 模拟器 ABI 用 `x86_64`，真机用 `arm64-v8a`；
- `android/`、`ios/` 由 Expo CNG 生成，禁止手改；
- 图标：`.\scripts\generate-assets.ps1` 生成占位图标，可替换为正式素材。

## 目录

```text
src/app/         路由：_layout、login、(tabs)、notes
src/api/         client / auth / notes / types
src/components/  base 基座组件 + NoteForm
src/session/     登录态持久化与会话上下文
src/ui/          theme / ThemeProvider / feedback / iconTones
src/utils/       格式化
```

开发规范见 [`docs/规范/APP开发规范.md`](../docs/规范/APP开发规范.md)。
