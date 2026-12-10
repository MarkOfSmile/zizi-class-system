# serva APP 开发规范

- 状态：定稿
- 适用范围：`app/` 双端 APP（Android / iOS）

---

## 1. 技术栈

| 项 | 约定 |
|---|---|
| 框架 | Expo SDK 58 / React Native 0.88 / TypeScript |
| 路由 | Expo Router（文件路由） |
| 登录 | 手机号免密登录（示例） |
| 状态 | React Context（会话、主题、反馈） |
| 安全存储 | `expo-secure-store` + 应用私有文件兜底 |
| UI | 语义 Token + `src/components/base` 基座组件 |
| 测试 | Jest + jest-expo |
| Lint | Expo ESLint |
| 应用标识 | Android package / iOS bundle id：`cn.fish.cloud.classbuddy` |

## 2. 工程结构

```text
app/
├── app.json                 # 应用名、包名、图标、插件
├── package.json             # 依赖与 typecheck/lint/test 脚本
├── src/
│   ├── app/                 # 路由：_layout、login、(tabs)、notes
│   ├── api/                 # client、auth、notes、types
│   ├── components/
│   │   ├── base/            # 基座组件（Page/NavBar/Card/Fields/Buttons/States...）
│   │   └── NoteForm.tsx     # 业务表单组件
│   ├── session/             # 登录态持久化与会话上下文
│   ├── ui/                  # 主题 Token、ThemeProvider、全局反馈、图标色板
│   └── utils/               # 格式化等纯函数
└── scripts/                 # dev.ps1 / build.ps1 / generate-assets.ps1
```

规则：

- 路由文件只放 `src/app/`；组件、Hook、工具放 `src/app/` 之外；
- `android/`、`ios/` 是 Expo CNG 生成物，禁止手改；原生配置写 `app.json` 或 config plugin；
- 新依赖优先 `npx expo install <package>` 解析 SDK 兼容版本；
- Expo / RN API 先读 SDK 58 文档，不凭记忆编写。

## 3. 路由

| 路径 | 文件 | 说明 |
|---|---|---|
| `/` | `src/app/(tabs)/index.tsx` | 笔记列表（登录后首页） |
| `/me` | `src/app/(tabs)/me.tsx` | 我的 |
| `/login` | `src/app/login.tsx` | 手机号登录 |
| `/notes/new` | `src/app/notes/new.tsx` | 新建笔记 |
| `/notes/[id]` | `src/app/notes/[id].tsx` | 笔记详情/编辑 |

- 根布局 `src/app/_layout.tsx` 负责 Provider、登录态恢复门禁与过期跳转；
- `(tabs)/_layout.tsx` 负责登录守卫：未登录 `Redirect` 到 `/login`；
- 深链接冷启动必须先等会话恢复完成，再渲染受保护页面。

## 4. API 客户端

- 统一走 `src/api/client.ts`：
  - `API_BASE`：按平台取默认值（Android 模拟器 `http://10.0.2.2:8080`，iOS 模拟器 / Web `http://localhost:8080`），可用 `EXPO_PUBLIC_API_BASE` 覆盖；
  - 自动附加 `Authorization: Bearer <token>`；
  - 统一解析 `ResponseResult`：成功码字符串 `"200"`；
  - `302` / `303` 触发全局登录失效处理；
  - 超时 30s，网络失败抛 `ApiError('-1', ...)`；
  - `request<T>` 返回 `data`；`requestPage<T>` 返回 `{records, pageParam}`；
- 业务 API 按域放 `src/api/<域>.ts`，类型放 `src/api/types.ts`；
- 后端 Long 主键以字符串返回，前端类型统一 `string`，禁止 `Number(id)`。

## 5. 会话与登录

- `SessionProvider` 负责恢复、登录、退出、刷新资料；
- 登录态双写 SecureStore + 私有 JSON 文件，启动时取过期时间最晚的有效副本；
- 登录失效由 `setUnauthorizedHandler` 统一清会话并跳转登录页；
- 登录页只保留手机号免密登录；未注册手机号由后端自动创建账号。

## 6. UI 规范

- 颜色、圆角、间距、字体一律使用 `useTheme()` 的 Token，禁止硬编码色值；
- 页面使用 `Page` + `NavBar`；列表用 `Card`；表单用 `TextField`；
- 空态 `EmptyState`、错误态 `ErrorState`、加载 `LoadingScreen` / `ActivityIndicator`；
- 轻提示 `useToast`，二次确认 `useConfirm`；
- 文案用普通用户能看懂的大白话，不出现技术术语；
- 明暗主题都要可读；新增颜色先加语义 Token。

## 7. 错误处理

- API 错误统一 `errorMessage(error)` 转文案；
- 页面首屏失败展示 `ErrorState` 并可重试；
- 提交类操作失败用 toast，不清空用户输入；
- 登录失效由全局处理，页面不重复跳转；
- 不吞异常；调试期日志用 `console.warn`，不提交敏感信息。

## 8. 命令与验证

```bash
cd app
npm install
npm run typecheck     # tsc --noEmit
npm run lint          # expo lint
npm test              # jest --runInBand
```

Android：

```powershell
.\scripts\dev.ps1                                   # 端口转发 + Metro
.\scripts\build.ps1 -Profile debug -Abi x86_64 -Install
.\scripts\build.ps1 -Profile release -Abi arm64-v8a
```

- 模拟器 API_BASE：`http://10.0.2.2:8080`；
- 真机：`adb reverse tcp:8080 tcp:8080`，API_BASE 用 `http://127.0.0.1:8080`；
- 模拟器自动化可用 android-emulator MCP（`android-dev` 技能）安装、启动、截图与 UI 操作。

iOS（仅 macOS）：

```bash
npm run prebuild:ios                 # expo prebuild -p ios，生成 ios/
npm run ios                          # expo run:ios
npx expo run:ios --device            # 选择真机
```

- 需要完整 Xcode 与 CocoaPods，仅装 Command Line Tools 不能构建；
- 模拟器 API_BASE：`http://localhost:8080`；
- 真机：`EXPO_PUBLIC_API_BASE=http://<Mac 局域网 IP>:8080`，后端监听 `0.0.0.0`；
- 开发期 ATS 放行本地网络，生产必须 HTTPS；
- 模拟器自动化可用 ios-simulator MCP（`dev-ios` 技能）构建、启动、截图与日志；
- 界面改动必须在模拟器或真机实际操作验证，不以类型检查/构建成功代替。

## 9. 测试

- 纯函数/模型测试放 `src/**/*.test.ts`；
- API 客户端测试用 mock fetch，覆盖成功、业务错误、登录失效、HTTP 错误；
- 组件测试按需引入 `@testing-library/react-native`（当前未默认安装，新增先评审）；
- 测试不依赖真实网络与后端。

## 10. 禁止事项

- 手改 `android/` / `ios/`；
- 硬编码颜色/间距（应用 Token）；
- 用 `Number(id)` 处理雪花 id；
- 在页面里直接拼请求或绕过 `client.ts`；
- 提交 `node_modules/`、`dist/`、`.expo/`、本地 `.env*.local`；
- 凭记忆使用 Expo/RN API。
