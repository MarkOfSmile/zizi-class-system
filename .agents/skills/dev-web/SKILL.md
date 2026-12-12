---
name: dev-web
description: 开发或修改 admin-web/ Web 管理端（React 19 + Vite + TypeScript + Ant Design 5）：工程结构、路由、API 客户端、固定账号会话、AntD 主题、typecheck/lint/Vitest/build、Vite 代理与浏览器联调时使用。
---

# Web 管理端开发（admin-web/）

## Overview

`admin-web/` 是 zizi英语的 Web 管理端：React 19 + Vite + TypeScript + Ant Design 5，桌面端优先。后端入口为 `/api/v1/web-admin/**`，固定账号登录、独立 JWT（`type=web-admin`，12 小时）。本技能负责该工程的页面/组件/API/会话实现、静态门禁与浏览器联调；后端接口与业务规则见 `dev-backend` 与 `docs/规范/WEB开发规范.md`。

## 工程结构

```text
admin-web/
├── package.json             # dev / build / preview / typecheck / lint / test
├── vite.config.ts           # /api 代理到 http://localhost:8080
├── tsconfig*.json
├── eslint.config.js
├── index.html
├── nginx.conf.example
└── src/
    ├── main.tsx             # ConfigProvider、SessionProvider、Router
    ├── router.tsx           # 路由表与登录守卫
    ├── api/                 # client、auth、textbooks、lessons、users、classes、types
    ├── auth/                # 会话存储与守卫
    ├── layout/              # AdminLayout
    ├── pages/               # login / textbooks / lessons / users / classes
    ├── components/          # PageHeader、ConfirmDelete、RoleTag、AudioPlayer
    └── utils/               # sentence、lessonDraft、timing、audioFile
```

- 页面只做展示与交互，请求统一走 `src/api/client.ts`；
- 路由集中在 `src/router.tsx`；`/login` 之外统一包 `AdminLayout` 与登录守卫；
- 纯函数放 `src/utils/`，与页面解耦并补 Vitest 用例；
- Long 主键统一 `string`，禁止 `Number(id)`。

## API 契约

- 响应 `{code, message, traceId, data, pageParam}`；成功码字符串 `"200"`；
- 登录失效 `"302"` / `"303"`：清会话并跳 `/login`；
- 基础路径相对 `/api`：开发由 Vite 代理，生产由 Nginx 反代；不写后端绝对地址；
- 统一附加 `Authorization: Bearer <token>`，超时 30 秒；
- `request<T>` 返回 `data`；`requestPage<T>` 返回 `{records, pageParam}`；
- 错误统一抛 `ApiError(code, message)`，页面用后端 `message` 提示。

## 会话

- `localStorage` 键 `classbuddy.admin.session`，结构 `{token, expiresAt, username}`；
- 启动时校验 `expiresAt`，过期即清除并跳登录；
- 退出只清本地会话，不调用服务端；
- 不保存密码，不把令牌写入日志。

## 主题与 UI

- `ConfigProvider`：主色 `#C43E0A`、圆角 8、`zhCN`；
- 页面 `PageHeader` + 内容区；表格 `Table`，加载 `loading`，空态 `Empty`，错误 `Alert`/`Result` 可重试；
- 删除、替换音频、重生成邀请码必须 `Modal.confirm`，文案写明影响；
- 表单用 `Form` 校验；成功/失败用 `message`；
- 1280px 宽度下无横向溢出，操作列固定宽度；不做移动端适配。

## 命令

```bash
cd admin-web
npm ci
npm run typecheck     # tsc --noEmit
npm run lint          # eslint .
npm test              # vitest run
npm run build         # tsc -b && vite build
npm run preview       # 预览 dist/
npm run dev           # http://localhost:5173
```

- `/api` 代理目标 `http://localhost:8080`；后端未启动时页面报网络错误属预期；
- 构建产物 `dist/`；静态托管需 SPA 回退与 `/api` 反代，示例见 `nginx.conf.example`；
- 新增依赖先确认与 React 19 / AntD 5 兼容；AntD 5 必须引入 `@ant-design/v5-patch-for-react-19`。

## 浏览器联调

1. 启动 PostgreSQL 与后端（`java -jar backend/serva-boot/target/classbuddy.jar`），健康检查 `UP`；
2. `cd admin-web && npm run dev`，浏览器打开 `http://localhost:5173`；
3. 用固定账号登录，按目标设计场景逐条操作；
4. 逐场景截图与 Network/接口证据落 `logs/web-e2e/<ts>/`；
5. 主智能体亲自读关键截图与原始输出裁决，不以构建成功替代。

音频场景优先浏览器文件选择；自动化不支持时改用接口上传，再在浏览器验证时间轴与播放，证据分别留存。

## Workflow

1. **界定改动**：确认页面、接口与交互；有原型时先读 `docs/需求/REQ-*/`，无原型以目标设计「前端与交互」为准；
2. **调查现状**：读 `src/pages`、`src/api`、`src/utils` 与后端 Controller/DTO，核对字段与错误码；
3. **最小实现**：沿用 `client.ts`、会话、主题与既有页面模式；纯函数先写用例；
4. **增量验证**：typecheck、lint、test 全通过；页面改动 `npm run build`；浏览器实际操作关键路径；
5. **交付**：说明页面行为、接口变化、验证命令、证据路径与未覆盖项。

## Completion Gate

- `npm run typecheck`、`npm run lint`、`npm test`、`npm run build` 通过（保留原始输出）；
- 破坏性操作（删除/替换/重生成邀请码）均有二次确认；
- 令牌只存 `localStorage`，未记录密码或令牌日志；
- API 走 `/api` 相对路径与 `client.ts`，无页面内直连 fetch；
- 页面改动在浏览器实际操作验证并留存截图/Network 证据；
- 未提交 `node_modules/`、`dist/`、本地环境文件。

## Common Mistakes

| 错误 | 正确处理 |
|---|---|
| 忘记 `@ant-design/v5-patch-for-react-19` 导致 React 19 运行期警告/异常 | 在入口最先引入补丁 |
| 页面直接 `fetch('http://localhost:8080/...')` | 统一 `client.ts` + 相对 `/api` |
| 用 `Number(id)` 处理雪花 id | 保持字符串 |
| 删除/替换只做单击直接提交 | `Modal.confirm` 写明影响 |
| 刷新子路由 404 | 托管侧配置 SPA 回退 `try_files $uri /index.html` |
| 以 typecheck/build 成功证明页面可用 | 浏览器实际操作并留存证据 |
| 在 `localStorage` 存密码 | 只存 token/expiresAt/username |
