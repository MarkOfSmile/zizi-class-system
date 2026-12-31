---
name: flow
description: class-system 需求到交付流程入口：按请求路由到子技能 flow-task-assets（生成目标设计与开发计划）、flow-delivery（按计划全栈交付与联调）或 flow-docs-merge（将临时设计收回合并到权威设计）；用户要求生成设计/开发计划/准备开发资产、按计划开发/全栈交付、收敛设计/合并文档或推进需求交付流程时使用。
---

# 需求与交付流程入口

`flow` 是 `.agents/skills/flow/` 下流程子技能的主技能。子技能目录嵌套在 `flow/` 下，不直接出现在技能列表中；执行时必须先由本技能判断阶段，再读取对应子技能的 `SKILL.md` 并严格按其工作流执行。

## 子技能路由

| 用户请求 | 子技能 | 入口文件 |
|---|---|---|
| 生成目标设计 / 开发计划 / 准备开发资产 | `flow-task-assets` | [flow-task-assets/SKILL.md](flow-task-assets/SKILL.md) |
| 按计划开发 / 全栈交付 | `flow-delivery` | [flow-delivery/SKILL.md](flow-delivery/SKILL.md) |
| 收敛设计 / 合并文档 | `flow-docs-merge` | [flow-docs-merge/SKILL.md](flow-docs-merge/SKILL.md) |

写 PRD / 产品需求文档由独立技能 `prd-writing` 负责，不路由到本技能。

## 执行规则

1. 按上表定位子技能；请求跨多个阶段且无法确定当前阶段时，先向用户确认，不猜测、不跳过阶段。
2. 先完整读取对应子技能的 `SKILL.md` 及其引用的文件，再按其工作流、门禁与边界执行；子技能内容与本文件冲突时以子技能为准。
3. 子技能中提及的 `flow-*` 名称均指本目录下的同组子技能；需要进入另一阶段时，读取对应 `flow/<子技能>/SKILL.md` 后按其执行。
4. 完整链路为 `prd-writing` → `flow-task-assets` → `flow-delivery` → `flow-docs-merge`；用户只要求其中某阶段时，只执行该阶段。
