# 班级小管家 APP

Expo SDK 58 / React Native 0.88 / TypeScript，Android 与 iOS 双端。当前功能：手机号登录、课文朗读与语音评测、朗读记录、课本管理。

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
| Android 真机（USB） | `http://127.0.0.1:8080`，先 `adb reverse tcp:8080 tcp:8080` |
| iOS 模拟器 | `http://localhost:8080`（默认） |
| iOS 真机 | `http://<Mac 局域网 IP>:8080`，后端监听 `0.0.0.0` |
| 覆盖 | `EXPO_PUBLIC_API_BASE=<url>` 后重启 Metro（`-c` 清缓存） |

iOS 开发期需放行本地明文 HTTP（`app.json` 的 ATS 配置），生产必须使用 HTTPS；真机首次连接局域网会请求「本地网络」权限。

## 调试与构建

Android：

```powershell
.\scripts\dev.ps1                                   # 端口转发 + Metro
.\scripts\build.ps1 -Profile debug -Abi x86_64 -Install
.\scripts\build.ps1 -Profile release -Abi arm64-v8a
```

- 模拟器 ABI 用 `x86_64`，真机用 `arm64-v8a`；
- 图标：`.\scripts\generate-assets.ps1` 生成占位图标，可替换为正式素材。

iOS（仅 macOS，需要完整 Xcode 与 CocoaPods）：

```bash
npm run prebuild:ios       # expo prebuild -p ios
npm run ios                # expo run:ios
npx expo run:ios --device  # 真机
```

- 仅安装 Command Line Tools 不能构建，`xcode-select -p` 必须指向 `Xcode.app`；
- `android/`、`ios/` 由 Expo CNG 生成，禁止手改、不入库；
- 模拟器自动化可用 ios-simulator MCP，见 `.agents/skills/dev-ios/SKILL.md`。

## 目录

```text
src/app/         路由：_layout、login、(tabs)、textbooks、lessons、records、admin
src/api/         client / upload / auth / textbooks / lessons / records / speech / admin
src/components/  base 基座组件 + reading / admin 业务组件
src/hooks/       练习会话等 Hook
src/media/       录音与示范音频（.native / .web）
src/session/     登录态持久化与会话上下文
src/ui/          theme / ThemeProvider / feedback / iconTones
src/utils/       格式化、句子处理
```

开发规范见 [`docs/规范/APP开发规范.md`](../docs/规范/APP开发规范.md)。
