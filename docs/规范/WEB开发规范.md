# serva WEB 开发规范

- 状态：定稿
- 适用范围：`admin-web/` Web 管理端

---

## 1. 技术栈

| 项 | 约定 |
|---|---|
| 框架 | React 19 + Vite + TypeScript（`strict`） |
| 路由 | React Router（SPA 路由） |
| UI | Ant Design 5 + `@ant-design/v5-patch-for-react-19` + `@ant-design/icons` |
| 状态 | 会话 Context + 页面局部状态；不引入全局状态库 |
| 测试 | Vitest + Testing Library（按需） |
| Lint | ESLint（flat config，typescript-eslint + react-hooks） |
| 目标环境 | 桌面浏览器，最小宽度 1280px；不做移动端适配 |

## 2. 工程结构

```text
admin-web/
├── package.json             # dev / build / preview / typecheck / lint / test
├── vite.config.ts           # /api 代理、Vitest 配置
├── tsconfig*.json
├── eslint.config.js
├── index.html
├── nginx.conf.example       # 生产静态托管与 /api 反代示例
└── src/
    ├── main.tsx             # 入口、ConfigProvider、Router
    ├── router.tsx           # 路由表与登录守卫
    ├── api/                 # client.ts、<域>.ts、types.ts
    ├── auth/                # 会话存储、SessionProvider、登录守卫
    ├── layout/              # AdminLayout（左侧菜单、顶部账号与退出）
    ├── pages/               # login / textbooks / lessons / users / classes
    ├── components/          # PageHeader、ConfirmDelete、RoleTag、AudioPlayer 等
    └── utils/               # sentence / lessonDraft / timing / audioFile 等纯函数
```

规则：

- 页面只做展示与交互，请求统一走 `src/api/client.ts`，禁止页面内直接 `fetch`；
- 纯函数（切句、时间轴、音频校验）放 `src/utils/`，与页面解耦并补 Vitest 用例；
- 类型放 `src/api/types.ts` 或模块同级 `types.ts`；Long 主键统一 `string`，禁止 `Number(id)`；
- `dist/`、`node_modules/`、本地 `.env*.local` 不入库。

## 3. 路由

| 路径 | 页面 | 说明 |
|---|---|---|
| `/login` | 登录 | 固定账号登录；已登录访问时跳 `/textbooks` |
| `/textbooks` | 课本列表 | 登录后默认页 |
| `/textbooks/:id` | 课本详情 | 按单元分组的课文列表 |
| `/textbooks/:id/lessons/new` | 新建课文 | 正文自动切句、句子编辑 |
| `/lessons/:id` | 课文编辑 | 句子编辑、保存、删除 |
| `/lessons/:id/audio` | 示范音频 | 上传/替换、整篇与逐句试听、时间轴 |
| `/users` | 用户管理 | 搜索、分页、教师标记、删除 |
| `/classes` | 班级管理 | 搜索、分页、查看/改名/删除 |
| `/classes/:id` | 班级详情 | 老师、邀请码、成员、改名、删除 |

- 除 `/login` 外的页面统一包在 `AdminLayout` 与登录守卫下；
- 未登录或会话过期重定向 `/login`，并保留原始路径用于登录后回跳；
- 路由刷新依赖托管侧 SPA 回退（见第 8 节）。

## 4. API 客户端

- 基础路径固定相对路径 `/api`：开发由 Vite 代理到 `http://localhost:8080`，生产由 Nginx 反代；前端不写后端绝对地址；
- 统一解析 `{code,message,traceId,data,pageParam}`：成功码字符串 `"200"`；
- 自动附加 `Authorization: Bearer <token>`；
- `302` / `303` 清会话并跳登录页；其它业务错误抛 `ApiError(code, message)`，页面用后端 `message` 提示；
- 超时 30 秒；网络失败统一转为可读错误；
- `request<T>` 返回 `data`，`requestPage<T>` 返回 `{records, pageParam}`；
- 业务 API 按域放 `src/api/<域>.ts`（auth、textbooks、lessons、users、classes）；
- 文件上传走直传三步：向业务接口申请上传登记凭证与预签名地址、浏览器 `PUT` 直传、向业务接口登记；管理端不向后端提交 `multipart` 表单；
- 直传 `PUT` 不带登录令牌（预签名地址自带访问权），非 2xx 一律视为失败。

## 5. 会话

- 令牌与账号信息存 `localStorage`，键 `classbuddy.admin.session`，结构 `{token, expiresAt, username}`；
- 应用启动时校验 `expiresAt`，过期即清除；
- 退出只清本地会话并跳 `/login`，不调用服务端；
- 不在 `localStorage` 存密码，不记录令牌到日志。

## 6. UI 与交互

- `ConfigProvider` 统一主题：主色 `#C43E0A`、圆角 8、中文 `zhCN`；颜色不散落在页面；
- 页面结构：`PageHeader` + 内容区；列表用 `Table`，筛选用 `Input` / `Select` / `Space`；
- 加载用 `Table.loading` / `Spin`，空态用 `Empty`，错误用 `Alert` 或 `Result` 并提供重试；
- 成功/失败提示用 AntD `message`；删除、替换音频、重生成邀请码必须 `Modal.confirm` 二次确认，文案写明影响；
- 表单用 `Form` 校验，必填与格式错误就地提示；
- 文案为普通用户可读的中文，不出现接口名、字段名等技术术语；
- 桌面端优先：1280px 宽度下表格不横向溢出，操作列固定宽度。

## 7. 音频与纯函数

- 示范音频上传分三步：`POST /lessons/{id}/audio/uploads` 申请凭证与预签名地址、浏览器 `PUT` 直传、`POST /lessons/{id}/audio/complete` 登记并触发转码定位；页面显示上传进度；
- 试听播放签名直链：`GET /lessons/{id}/audio` 返回 `{audioVersion, url, expiresAt, …}`，把 `url` 交给 `<audio>` 播放，不取 `blob`；直链过期后重新请求业务接口取新地址；
- 以 `/api/v1/storage/` 开头的相对直链与页面同源，直接使用（开发由 Vite 代理、生产由 Nginx 反代到后端）；绝对地址原样使用；
- 浏览器直传到对象存储依赖存储桶的跨域规则，允许来源须包含管理端的访问地址（开发调试加 `http://localhost:5173`）；
- 逐句试听用 `currentTime` 定位、`timeupdate` 在 `endMs` 停止；
- 切句、合并、拆分、时间轴校验、音频格式/大小校验从 APP `app/src/utils/sentence.ts`、`app/src/components/admin/lessonDraft.ts`、`timing.ts`、`audioFile.ts` 移植，保持同一套规则；
- 纯函数必须有 Vitest 用例，覆盖空文本、单句、多句、超长句、时间轴越界等边界。

## 8. 命令与验证

```bash
cd admin-web
npm ci
npm run typecheck     # tsc --noEmit
npm run lint          # eslint .
npm test              # vitest run
npm run build         # tsc -b && vite build，产物 dist/
npm run preview       # 本地预览构建产物
npm run dev           # Vite dev server，默认 5173
```

- 开发：`npm run dev`，浏览器打开 `http://localhost:5173`；`/api` 由 Vite 代理到 `http://localhost:8080`，不依赖 CORS；
- 构建：产物 `admin-web/dist/`；静态托管需配置 SPA 回退（`try_files $uri /index.html`）并把 `/api` 反代到后端，示例见 `admin-web/nginx.conf.example`；
- 提交前至少通过 typecheck / lint / test；涉及页面的改动必须 `npm run build`；
- 不以 typecheck / build 成功代替浏览器实际操作。

## 9. 浏览器联调

- 使用会话可用的浏览器自动化能力打开 `http://localhost:5173`，按目标设计「验证方案」逐场景操作；
- 每个场景留存截图与 Network/接口证据，落 `logs/web-e2e/<ts>/`；
- 真实联调不得用 Mock、单元测试或旧截图替代；失败只记录现象与证据，不在联调中改业务代码；
- 音频场景优先使用浏览器文件选择；自动化不支持时改用接口完成直传三步（申请、`PUT`、登记），再在浏览器验证时间轴与播放，证据分别留存；
- 联调结束关闭浏览器与本次启动的 dev server。

## 10. 禁止事项

- 页面内直接拼请求或绕过 `src/api/client.ts`；
- 写后端绝对地址（代理与反代负责转发）；
- 硬编码主题色/间距（统一走主题与 AntD Token）；
- 用 `Number(id)` 处理雪花 id；
- 在 `localStorage` 保存密码或把令牌写入日志；
- 使用 `any` 绕过类型检查；
- 提交 `node_modules/`、`dist/`、本地环境文件。
