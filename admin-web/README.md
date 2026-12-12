# 班级小管家 Web 管理端

React 19 + Vite + TypeScript + Ant Design 5，桌面端优先。后端入口为 `/api/v1/web-admin/**`，固定账号登录，独立 `web-admin` 令牌。

## 本地运行

前置：Node.js 20+、后端已在 `http://127.0.0.1:8080` 启动。

```bash
npm ci
npm run dev          # http://localhost:5173
```

`/api` 由 Vite 代理到 `http://127.0.0.1:8080`，不依赖 CORS。

固定账号由后端 `serva.web-admin.username/password` 配置，本地默认见 `backend/serva-boot/src/main/resources/application.yml`，可用 `SERVA_WEB_ADMIN_USERNAME` / `SERVA_WEB_ADMIN_PASSWORD` 覆盖。

## 校验

```bash
npm run typecheck
npm run lint
npm test
npm run build        # 产物 dist/
npm run preview      # 预览构建产物
```

## 生产部署

- 静态托管 `dist/`，SPA 路由需回退到 `index.html`；
- `/api` 反代到后端 8080，参考 `nginx.conf.example`；
- 管理端仅建议在内网或 HTTPS 后暴露，固定账号密码必须通过环境变量覆盖。

## 页面

| 路径 | 页面 |
|---|---|
| `/login` | 固定账号登录 |
| `/textbooks` | 课本列表、新建/编辑/删除 |
| `/textbooks/:id` | 课本详情、按单元分组的课文列表 |
| `/textbooks/:id/lessons/new` | 新建课文（正文自动切句、合并/拆分/改句） |
| `/lessons/:id` | 编辑课文 |
| `/lessons/:id/audio` | 上传/替换示范音频、整篇与逐句试听、毫秒级时间轴 |
| `/users` | 用户搜索、分页、教师标记、删除 |
| `/classes` | 班级搜索、分页、查看/改名/删除 |
| `/classes/:id` | 班级详情、邀请码、成员、改名/删除 |
