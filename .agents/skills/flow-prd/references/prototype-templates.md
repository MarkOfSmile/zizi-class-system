# APP 原型模板与真实代码提取协议

flow-prd Step 4.2 APP 原型的模板使用与基线提取协议。serva 只产出 APP 端原型。

## 总规则

1. **基线唯一来源 = `app/` 真实源码**。稳定基线（主题 Token、基座组件、外壳骨架、全局字体底色）经**基线快照**缓存读取：`docs/designs/基线快照/app-基线快照.md`。快照记录每个来源源码文件的锚点（`git hash-object` blob SHA，含未提交变更）；锚点全部一致时直接采用快照、不重读源码；部分失效只重读失效文件并更新快照值与锚点；快照缺失时全量提取并首次生成（随需求资产入库）。目标页面骨架不经快照，始终读取当次真实源码逐项提取。禁止从历史原型（`docs/需求/REQ-*/app/`）复制 Token、组件类、页面结构或场景内容。
2. **模板只提供固定脚手架与提取槽**：`.agents/skills/flow-prd/assets/prototype-templates/app-prototype.html`。模板不含基线值——未校准时以中性灰兜底呈现，即「尚未读取真实源码」的可视信号；模板内注释里的变量名/类名清单只是提取导航，新增/删除以源码为准。
3. **使用步骤**（模板文件头同步内置）：
   ① 复制模板到所属需求/子需求目录的 `app/index.html`；拆分需求按子需求归属存放，不上提到需求集根级；
   ② 取基线值——稳定基线经基线快照；目标页面骨架始终读取真实源码；
   ③ 逐值填入【校准槽】、按场景提取组件与页面骨架填入【提取槽】；
   ④ 用需求场景替换 DEMO 场景，删除模板说明注释与 DEMO；
   ⑤ 文件头改写为**本次基线来源清单**（快照路径与锚点校验结果、失效重读文件、目标页面源码文件），供关卡 3 评审追溯。
4. **换算口径**：RN 使用 dp，源码数值与 **390 × 844 原型机框一一对应，不 ÷2**；颜色与渐变原样照抄。
5. **需求专属类前缀**：`pf{需求号}-`（如 `pf001-`），只追加、不重写从源码提取的基线类；落地时写入对应页面 `StyleSheet` 或 `src/ui` 的需求段。
6. **单文件自包含**：样式内联，无外部 CSS/JS 依赖；APP 端无 JS。
7. **生成前确认**：复制模板前必须先完成 SKILL.md Step 4.2 的功能点清单暂停确认，PM 确认通过后才动模板。
8. **界面文案大白话**：全部用户可见文案用日常用语，不出现技术术语。

## app（serva HTML 设计稿）

模板：[assets/prototype-templates/app-prototype.html](../assets/prototype-templates/app-prototype.html)｜产出：`docs/需求/REQ-xxx/app/index.html`

| 提取项 | 真实源码（唯一权威） | 填入 |
|---|---|---|
| Token（全量） | `app/src/ui/theme.ts`（colors / radius / spacing / fonts，明暗两套） | 校准槽 1 |
| 基座组件库 | `app/src/components/base/`（Page / NavBar / Card / SectionHeader / Segmented / Avatar / Buttons / Fields / Tags / States / KeyValueRow / BottomSheet / BottomTabBar / Icon / IconTile / SwipeActionRow） | 提取槽 2 |
| 反馈与弹层 | `app/src/ui/feedback.tsx`（Toast / Confirm）；`components/base/BottomSheet.tsx` | 提取槽 2 |
| 外壳骨架与全局 | `app/src/app/_layout.tsx`（Provider、Stack、headerShown false、底色 token、slide_from_right、StatusBar）、`app/src/app/(tabs)/_layout.tsx`（2 Tab：笔记 / 我的）、`app.json`（应用名 serva、竖屏、userInterfaceStyle automatic、启动底色 #F6F5F1） | 校准槽 2 |
| **目标页面范式** | 登录 `app/src/app/login.tsx`；列表 `app/src/app/(tabs)/index.tsx`；我的 `app/src/app/(tabs)/me.tsx`；表单 `app/src/app/notes/new.tsx`、`notes/[id].tsx`；表单组件 `app/src/components/NoteForm.tsx` | 提取槽 3 |

视觉要点（以源码为准）：

- 暖白页面底 `#F6F5F1`，卡片白底大圆角，柿子橙 `#C43E0A` 作为强调色；
- 正文 12~15，标题 17~30，字重 500~700；主按钮胶囊形；
- 卡片默认无阴影，用发丝线 `line` 分隔；空态/错误态使用圆环图标；
- 底栏两个 Tab（笔记 / 我的），图标用 `components/base/Icon` 的 `script` / `user`；
- 明暗两套 Token 都必须在原型中覆盖（至少展示浅色主场景，深色在页面说明中注记）。

## 与真实代码的边界

- **PRD 阶段原型（本协议）**：评审介质，落在所属需求目录，使用本模板 + 真实代码提取。
- **设计阶段视觉权威**：以 `app` 真实源码（`src/ui/theme.ts` + `components/base` + 目标页面）为唯一视觉权威。PRD 原型与其冲突时，以真实代码为准，并在原型说明注记偏离点。

## 生成要求（产出后不做自动检测）

以下为生成原型时须自行满足的要求。**原型产出后不再自动检测**（不检查布局、视觉、基线值、状态覆盖），是否满足由产品经理在关卡 3 人工评审时确认：

- 文件头附**基线来源清单**（快照路径与锚点校验结果、失效重读与目标页面的源码文件）；
- 校准槽无残留空位/注释占位，DEMO 场景与模板说明已删除；
- Token、组件类、页面骨架可溯源到清单中的源码文件；无从历史原型复制的痕迹；
- 场景覆盖空/错/加载态（要求同 SKILL.md Step 4.2）。
