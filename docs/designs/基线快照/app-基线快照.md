# APP 基线快照

> 生成日期：2026-12-10（2026-12-13 刷新锚点）｜ 用途：`prd-writing` 生成 APP 原型时复用稳定基线，避免每次全量读取源码。
> 锚点算法：`git hash-object <文件>`（含未提交变更）。锚点全部一致时直接采用本快照；失效只重读失效文件并更新本文件；目标页面骨架仍必须读取当次真实源码。
> 首次生成：REQ-001 朗读课本原型（此前快照缺失，按 `app/` 真实源码全量提取）。

## 一、源码锚点

| 文件 | blob SHA |
|---|---|
| `app/src/ui/theme.ts` | `0956037980aa16a8471a3c443c4fa71b81a83f92` |
| `app/src/ui/ThemeProvider.tsx` | `e259d7c0478c4627c8655a3466fbe2215360287f` |
| `app/src/ui/feedback.tsx` | `2abf29f1a264ff8b8911dc3a027336ac99eddd3a` |
| `app/src/ui/iconTones.ts` | `9221726a5283fde6435cfbbb3c76dcec70903d87` |
| `app/src/components/base/index.ts` | `ce6946958331b0f199b7a0b0911ab3861ff58bb0` |
| `app/src/components/base/Page.tsx` | `4f0e24bb139d1a0f957eba632714667e457ad429` |
| `app/src/components/base/NavBar.tsx` | `0397439e9eab09ca8c957f198bf7f54e8cd00bd6` |
| `app/src/components/base/Buttons.tsx` | `0f49b7af8e7cea850d88b8ae0921aa6ff0163561` |
| `app/src/components/base/Fields.tsx` | `32882ad70f033a5952a8cca12a442ecc0bf66402` |
| `app/src/components/base/States.tsx` | `91d4ed7b3646b282c5c3692d76d68592a1d3d8fb` |
| `app/src/components/base/Card.tsx` | `a616e2814df03360129186f2cf38f173dc3fc7d4` |
| `app/src/components/base/SectionHeader.tsx` | `57d9f651f2f123c9a2abf7cfb5b53eb3620a3cf0` |
| `app/src/components/base/Tags.tsx` | `e98c7c4caa545cdce74d4c1b530c315dcbe4444c` |
| `app/src/components/base/Segmented.tsx` | `0878c7aedb6be945217c5e5efe3e5f821e0df0a2` |
| `app/src/components/base/Avatar.tsx` | `a4be6a242d517cfffdb951680276cca2d7caf0c1` |
| `app/src/app/_layout.tsx` | `73017a250babe92b8a99b1b00e6ee5ed79e25d0d` |
| `app/src/app/(tabs)/_layout.tsx` | `9aff7097d942d8b71a262d304b10b7915fefc5c2` |
| `app/app.json` | `6edcf49f6350aaaa584d16755af7ad5637bb3b8b` |

## 二、主题 Token（`app/src/ui/theme.ts`）

### 浅色

| Token | 值 |
|---|---|
| bg | `#F6F5F1` |
| surface | `#FFFFFF` |
| surface2 | `#EFEEE9` |
| surface3 | `#E5E3DC` |
| line | `rgba(33,30,27,.08)` |
| lineStrong | `rgba(33,30,27,.16)` |
| fg | `#211E1B` |
| fg2 | `#57524C` |
| fg3 | `#736D65` |
| accent | `#C43E0A` |
| onAccent | `#FFFFFF` |
| success | `#187A3E` |
| successSoft | `rgba(24,122,62,.10)` |
| pending | `#2568C4` |
| pendingSoft | `rgba(37,104,196,.10)` |
| danger | `#C4342B` |
| dangerSoft | `rgba(196,52,43,.10)` |
| scrim | `rgba(33,28,23,.45)` |

### 深色

| Token | 值 |
|---|---|
| bg | `#131214` |
| surface | `#1B1A1E` |
| surface2 | `#232227` |
| surface3 | `#2E2C32` |
| line | `rgba(255,255,255,.08)` |
| lineStrong | `rgba(255,255,255,.16)` |
| fg | `#F3F0EB` |
| fg2 | `#BDB8B1` |
| fg3 | `#928E88` |
| accent | `#FF8A3D` |
| onAccent | `#1A1108` |
| success | `#5BD68F` |
| successSoft | `rgba(91,214,143,.14)` |
| pending | `#7AB8FF` |
| pendingSoft | `rgba(122,184,255,.15)` |
| danger | `#FF6259` |
| dangerSoft | `rgba(255,98,89,.15)` |
| scrim | `rgba(9,8,10,.62)` |

### 圆角 / 间距 / 字体

- radius：`card=20`、`item=18`、`thumb=12`、`pill=999`、`dialog=24`
- spacing：`page=16`、`gap=10`、`gap12=12`
- fonts：body 系统字体；num 安卓 `sans-serif-condensed`、iOS `DIN Alternate`

## 三、外壳骨架

- 根布局：`SafeAreaProvider → ThemeProvider → SessionProvider → FeedbackProvider → Stack`
- Stack：`headerShown:false`、`contentStyle.backgroundColor=colors.bg`、`animation:'slide_from_right'`
- 登录恢复门禁：恢复完成前渲染 `LoadingScreen`；登录过期 `router.replace('/login?expired=1')`
- Tabs：2 个（笔记 / 我的）；`tabBarActiveTintColor=colors.accent`、未选中 `fg3`、surface 底 + `line` 顶边、标签 11
- `app/app.json`：name `zizi英语`、slug `class-system`、scheme `classsystem`、竖屏、`userInterfaceStyle:automatic`、启动底色 `#F6F5F1`、包名 `cn.fish.cloud.classbuddy`

## 四、基座组件（`app/src/components/base`）

- `Page`：SafeAreaView + KeyboardAvoidingView + ScrollView，支持 header/footer/scrollRef；底色 `bg`、左右 16、底部 24、gap 12
- `NavBar`：返回 + 标题/副标题 + 右侧文字/节点；高 52、左右 44、标题 17/600、返回 30、右动作 13/600 accent
- `Card`：surface 底、大圆角、无阴影；`radius` 档位 card=20 / item=18
- `SectionHeader`：16/600 标题 + 13 fg2 动作
- `Buttons`：Primary/Secondary/Ghost/Danger；高 44、胶囊；禁用 opacity 0.45
- `Fields`：SearchField、TextField（label 12/500 fg3，框 46 r12 surface2，多行 84）、FormRow
- `Tags`：Chip（34 胶囊，选中 fg 底/bg 字）、Tag、StatusTag（22 高 r6，success/pending/danger 软底）
- `States`：EmptyState / ErrorState（72 圆环 + 30 图标 + 16/600 标题 + 13 fg3 说明）、SkeletonList、LoadingBlock、LoadingScreen
- `Segmented`、`Avatar`、`BottomSheet`、`Icon`（24 viewBox，线宽 1.7）、`IconTile`、`SwipeActionRow`、`KeyValueRow`

## 五、反馈与弹层

- `feedback.tsx`：Toast（底部 64 深色胶囊，2.2s）、Confirm（r24，maxWidth 316，按钮 42；标题 16.5/600、文案 12.5/22）
- Toast 用 `useToast()`；确认用 `useConfirm()` 返回 Promise<boolean>

## 六、使用限制

- 目标页面骨架（列表、详情、表单、我的）不缓存，必须读取当次源码（`app/src/app/**`）；
- 本快照只用于 Token、基座组件、外壳与全局样式；
- 需求专属样式以 `pf{需求号}-` 前缀追加，不改基线类；
- 快照与源码冲突时以源码为准，并更新本文件与锚点。
