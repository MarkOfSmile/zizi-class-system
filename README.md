# 班级小管家 · class-system

面向班级日常教学的作业与打卡管理工具：班级管理、作业发布与打卡、手写周报、语音评测。

## 当前状态：rebuild/serva 重建期

本项目正在 `rebuild/serva` 分支上用 serva 脚手架（Spring Boot 多模块后端 + Expo APP）**全量重建**：

- 旧 P1 实现（React Web + Spring Boot/MySQL + 微信小程序）保留在 `main` 分支与 `legacy-p1` 标签，本分支已移除；
- 旧文档迁入 `docs/legacy/`，旧上传数据在 `legacy-data/`（不入 Git）；
- 当前保留 serva 示例（手机号 + 密码登录 + 笔记 CRUD + 文件上传）作为骨架基线，Phase 2 起替换为班级业务。

## 技术栈

- 后端：Spring Boot 3.5.7 / Java 17，Maven 多模块（模块名暂沿用 serva-*），MyBatis-Plus，PostgreSQL 16；
- 前端：Expo SDK 58 / React Native 0.88（Expo Router），应用名「班级小管家」，包名 `cn.fish.cloud.classbuddy`；
- Java 包名：`cn.fish.cloud.classbuddy`；数据库：`classbuddy`，本地账号 `classbuddy`/`classbuddy`，表前缀 `cs_`。

## 目录

```text
backend/          Spring Boot 多模块后端（serva-boot 为启动模块，产物 classbuddy.jar）
app/              Expo APP（Expo Router，src/ 结构）
db/schema/pg/     PostgreSQL 结构脚本（按序号执行）
docs/规范/        研发规范（索引见 docs/README.md）
docs/legacy/      旧 P1 文档
legacy-data/      旧 P1 上传数据（不入 Git）
spike/data/       Phase 1 spike 素材说明（raw 不入 Git）
```

## 快速开始

```bash
# 1. 数据库（本机 PostgreSQL 16；首次按序号执行全部结构脚本）
for f in db/schema/pg/*.sql; do
  psql "postgresql://classbuddy:classbuddy@127.0.0.1:5432/classbuddy" -f "$f"
done

# 2. 后端（默认 8080）
mvn -f backend/pom.xml clean package -DskipTests
java -jar backend/serva-boot/target/classbuddy.jar

# 3. APP
cd app && npm ci && npm start
```

环境变量模板见 `.env.example`（数据库、JWT、文件路径、语音评测密钥位）；`.env` 不入 Git。

## 验证命令

```bash
mvn -f backend/pom.xml clean test
cd app && npm run typecheck && npm run lint && npm test
```

## spike 数据目录

Phase 1 spike（语音评测 / 打卡视频）需要真实样例：把 10–20 条**匿名**学生打卡视频/图片及配套标注（作业文本、手写周报、错词标注）放到 `spike/data/raw/`。raw 数据**不入 Git**；采集前必须取得家长授权。视频用 ffmpeg 抽音频，手写周报做弱标注。详见 [spike/data/README.md](spike/data/README.md)。

## 隐私说明

- 学生相关素材必须匿名化，不含姓名、班级、学校等可识别信息；
- 涉及未成年人的数据采集必须先取得家长授权；
- `spike/data/raw/`、`legacy-data/`、`.env`、`data/` 均已在 `.gitignore` 中忽略，不入库；
- 请勿把真实密钥提交到仓库，一律走环境变量或密钥注入。
