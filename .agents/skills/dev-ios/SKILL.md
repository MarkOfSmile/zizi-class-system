---
name: dev-ios
description: 开发、调试或构建 app/ 的 iOS 端（Expo SDK 58 / React Native 0.88，macOS + Xcode）：iOS 工程配置、API 地址与 ATS、麦克风权限、模拟器/真机运行及平台差异时使用。
---

# iOS 开发（app/）

## Overview

`app/` 是 zizi英语的跨平台客户端（Expo SDK 58 / React Native 0.88 / TypeScript），同一套代码同时产出 Android 与 iOS。iOS 侧 bundle id 为 `cn.fish.cloud.classbuddy`，应用名「zizi英语」。

与 `dev-app` 的分工：

- `dev-app`：跨平台业务代码（页面、组件、API、会话）与 Android 构建/调试；
- `dev-ios`：iOS 工程配置、构建链路、模拟器/真机运行与 iOS 平台差异。

业务代码以真实后端契约为准；平台专属实现只放在 `.native.ts` / `.web.ts` 或 `app.json`。

## 前置环境

| 项 | 要求 |
|---|---|
| 系统 | macOS（iOS 构建只能在 macOS 上完成） |
| Xcode | 完整 Xcode（App Store 安装），`xcode-select -p` 指向 `Xcode.app`，不能只用 Command Line Tools |
| CocoaPods | `pod --version` 可执行 |
| iOS Simulator | `xcrun simctl list devices available` 有可用设备 |
| Node.js | 20+（推荐 22/24） |

首次安装 Xcode 后先完成许可与组件（需要用户本人输入密码）：

```bash
sudo xcodebuild -license accept
sudo xcodebuild -runFirstLaunch
brew install cocoapods
xcodebuild -downloadPlatform iOS   # 没有模拟器运行时时执行，体积较大
```

再自检：

```bash
xcodebuild -version
pod --version
xcrun simctl list devices available
```

任一不满足即报告环境阻塞，不要用类型检查或 Android 模拟器结果代替 iOS 运行验证。`simctl` 报未同意许可时，只能由用户执行 `sudo xcodebuild -license accept`；`brew install cocoapods` 同样会被该许可阻塞。

`brew install cocoapods` 下载过慢时，可用 Homebrew 便携 Ruby 安装（gem 目录中的 `4.0.0` 随 Ruby 版本调整）：

```bash
PR=/opt/homebrew/Library/Homebrew/vendor/portable-ruby/current/bin
"$PR/gem" install cocoapods --user-install --no-document
export PATH="$PR:$HOME/.local/share/gem/ruby/4.0.0/bin:$PATH"
pod --version
```

`pod install` 会下载数百 MB 预编译 Pod；`expo run:ios` 会复用已生成的 `ios/` 并自动启动 Metro。

## 工程配置（app.json）

iOS 原生配置只写 `app.json`，`ios/` 是 Expo CNG 生成物，禁止手改、不入库。

- `ios.bundleIdentifier`：`cn.fish.cloud.classbuddy`；
- `ios.buildNumber`：递增的构建号；
- `ios.infoPlist.NSLocalNetworkUsageDescription`：真机访问 Mac 局域网后端时系统会弹「本地网络」权限；
- `ios.infoPlist.NSAppTransportSecurity`：开发期放行本地明文 HTTP；**上线必须使用 HTTPS**，不要保留 `NSAllowsArbitraryLoads`；
- 麦克风用途文案由 `expo-audio` 插件的 `microphonePermission` 生成 `NSMicrophoneUsageDescription`，不要另写一份；
- 上架前确认 `assets/icon.png` 为 1024×1024 且无透明通道（App Store 不接受 alpha）。

修改配置后重新生成：

```bash
cd app
npx expo prebuild -p ios --no-install
```

## 生成、运行与调试

```bash
cd app
npm install
npx expo prebuild -p ios          # 生成 ios/ 并安装 Pods
npm run ios                       # 等价 npx expo run:ios
npx expo run:ios --device         # 选择真机
```

- 首次或配置变更后必须重新 prebuild；只改 JS/TS 走 Metro 热更新；
- 用 Xcode 打开 `ios/*.xcworkspace`（不是 `.xcodeproj`）；
- 真机调试需要 Apple Developer 账号与签名（Xcode 自动签名或 EAS）；
- `ios/` 已在 `app/.gitignore` 中忽略，不要提交；
- Xcode 27 的模拟器 UI 在 `Xcode.app/Contents/Applications/DeviceHub.app`，`open -a Simulator` 与 MCP 的 `openSimulator` 会报找不到 Simulator；`simctl` 的构建/启动/截图不受影响。

模拟器自动化（ios-simulator MCP，`ios-dev` 技能）：

1. `ios_preflight` 确认完整 Xcode / simctl 可用；
2. `ios_list_simulators` / `ios_boot_simulator` 选择并启动设备；
3. `ios_build_and_run` 构建、安装并启动（必要时传 `udid`）；
4. `ios_screenshot` 截图留证，`ios_logs` 查运行日志；
5. UI 自动化 `ios_ui_*` 依赖 `idb`；不可用时只做构建/截图，并说明限制。

工具名以当前会话实际暴露的 `mcp__...__ios_*` 为准，不要凭记忆拼工具名。

## API_BASE 与网络

默认值在 `src/api/client.ts`，按平台选择；真机没有 `adb reverse` 等价物。

| 运行方式 | API_BASE | 说明 |
|---|---|---|
| iOS 模拟器 | `http://localhost:8080` | 模拟器与宿主机共享网络 |
| iOS 真机 | `http://<Mac 局域网 IP>:8080` | 用 `EXPO_PUBLIC_API_BASE` 覆盖，后端监听 `0.0.0.0` |
| 显式覆盖 | `EXPO_PUBLIC_API_BASE=<url>` | 修改后重启 Metro（`-c` 清缓存） |

- iOS ATS 默认拦截明文 HTTP：开发期放行本地网络，生产切 HTTPS；
- 真机首次连接局域网会请求本地网络权限，拒绝后所有请求失败；
- 后端 CORS 只影响 Web，不影响原生请求；
- 文件下载与示范音频走 `Authorization` 头，iOS 播放器同样支持。

## iOS 平台差异

- **录音**：`expo-audio` 使用 `RecordingPresets.HIGH_QUALITY`，输出 m4a；首次录音弹麦克风权限；
- **播放**：iOS 静音键会静音播放，需要 `setAudioModeAsync({ playsInSilentMode: true })` 并实测；
- **登录态**：`expo-secure-store` 在 iOS 使用 Keychain，卸载 App 不会清除，重装后可能仍保持登录；
- **文件选择**：`expo-document-picker` 从「文件」App 选择 mp3/m4a/wav，真机验证文件可见性与上传；
- **导航**：原生 Stack 支持侧滑返回，自定义 `NavBar` 的返回不要拦截手势；
- **布局**：`SafeAreaView` 处理刘海/Home Indicator；iPad 已启用 `supportsTablet`，需检查拉伸；
- **键盘**：`Page` 的 `KeyboardAvoidingView behavior="padding"` 在 iOS 语义正确，表单页需实测；
- **后台能力**：当前 `enableBackgroundPlayback` / `enableBackgroundRecording` 均为 false，不需要 `UIBackgroundModes`。

## 验证命令

```bash
cd app
npm run typecheck
npm run lint
npm test
npx expo config --type public   # 校验 app.json 与插件配置
```

iOS 运行验证至少覆盖：登录 → 课本列表 → 课文朗读/录音评测 → 管理端上传音频 → 明暗主题与安全区。

## Completion Gate

- `npm run typecheck`、`npm run lint`、`npm test` 全部通过（保留原始输出）；
- `app.json` 的 iOS 配置通过 `expo config --type public` 校验；
- 界面改动在 iOS 模拟器或真机实际操作验证，留存截图/日志；
- 未手改 `ios/`；
- 涉及网络时确认 API_BASE 与 ATS 配置匹配当前运行方式；
- 无法构建时明确报告缺失的 Xcode/CocoaPods/签名条件，不伪造运行结果。

## Common Mistakes

| 错误 | 正确处理 |
|---|---|
| 只有 Command Line Tools 就尝试 iOS 构建 | 安装完整 Xcode 并切换 `xcode-select` |
| 手改 `ios/` 生成工程 | 改 `app.json` 或 config plugin，重新 prebuild |
| iOS 模拟器用 `10.0.2.2` | 用 `localhost`；真机用 Mac 局域网 IP |
| 生产包保留 ATS 明文放行 | 上线切 HTTPS 并移除 `NSAllowsArbitraryLoads` |
| 把 Android 模拟器验证当成 iOS 验证 | 在 iOS 模拟器/真机实际操作并留证 |
| 忽略静音键、Keychain 残留等平台差异 | 按上文差异逐项实测 |
| 提交 `ios/`、Pods 或签名文件 | 确认 `.gitignore` 生效 |
