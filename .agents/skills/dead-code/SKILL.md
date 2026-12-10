---
name: dead-code
description: 发现并清理 serva 后端（backend/serva-*）中的死代码（未使用方法、字段、导入、参数等）；检测确认即删除，不逐项等待用户确认，全部模块清理完毕后运行单元测试。
---

# 死代码检测与清理（serva）

发现并清理后端业务模块中的死代码。优先使用 IDEA MCP（IntelliJ 语义分析，理解 Spring 上下文与跨模块引用），PMD 作为回退。

## 执行流程

按下列顺序逐模块推进，每个模块执行一个完整循环：**检测 → 清理 → 验证**。检测确认的死代码直接清理，不逐项确认；完成一个模块并通过验证后再进入下一个，禁止跨模块攒批检测或攒批清理。全部模块完成后收尾：全量重扫 + 单元测试。

**清理顺序**（自顶向下，与调用方向同向）：

1. `serva-web-app`（端入口）
2. `serva-core`（业务核心）
3. `serva-infrastructure`（最底层）

理由：先清下层时，被上层死代码引用的下层方法查得到调用者、不会被判死；自顶向下时，到达每层时其跨层调用者已是最新状态。

**契约与公共模块不动**：`serva-common`、`serva-starter-*`、`serva-boot` 属于公共设施与装配层，不参与检测报告与清理；发现问题只记录，不删除。

## 阶段一：检测当前模块

### 首选：IDEA MCP（IntelliJ 语义分析）

```
mcp__jetbrains__lint_files
  files: [<目标文件路径列表>]
  min_severity: "warning"
  projectPath: "C:/Users/57172/github/serva"
```

关注以下 WARNING：

- `形参 'xxx' 从未使用` —— 未使用方法参数
- `字段 'xxx' 从未使用` —— 未使用字段
- `方法 'xxx' 从未使用` —— 可疑未使用方法
- `导入 'xxx' 从未使用` —— 未使用导入
- `局部变量 'xxx' 从未使用`

再用 `mcp__jetbrains__analyze_calls` 对可疑方法做全工程引用分析；`search_symbol` 辅助定位。

### 回退：PMD

```bash
cd backend
python ../.agents/skills/dead-code/scripts/detect_dead_code.py --module serva-core --output text
```

规则集：`.agents/skills/dead-code/scripts/pmd-dead-code-ruleset.xml`。PMD 只覆盖静态可判定的未使用项，交叉验证仍以 IDEA 为准。

## 阶段二：清理

### 确认即删

- 未使用导入、未使用私有字段/方法、未使用局部变量、未使用方法参数：直接删除；
- 未使用 public 方法：先用 `analyze_calls` + 全局搜索确认零调用，再删除；接口方法需同时检查实现类与所有调用方；
- 删除后同步删除仅被它使用的常量、转换器、DTO；
- 每次只删除当前模块代码，不跨模块顺手清理。

### 豁免清单（不判死）

| 类别 | 原因 |
|---|---|
| Controller 的 public 方法 | Spring MVC 入口，源码零调用但由框架调用 |
| `@Bean` / `@Configuration` / 自动装配类 | Spring 容器入口 |
| `main` 方法、`@PostConstruct`、`InitializingBean` | 框架生命周期入口 |
| Entity / DTO / Request / Response 的 getter/setter | Jackson / MyBatis 反射使用 |
| 枚举常量 | 可能被 `name()`、数据库值或反射使用；删除前全局搜索字符串值 |
| Mapper 接口方法 | 可能被 XML 或动态 SQL 引用 |
| 测试代码 | 不参与生产死代码清理 |

### 不确定时

- 语义分析无法证伪的（反射、序列化、框架约定）：保留并在报告登记「疑似但未确认」；
- 影响公共模块契约：只记录，不修改；
- 同一根因连续 2 次清理后编译失败：回滚该模块改动并报告。

## 阶段三：验证

每个模块清理后：

```bash
mvn -B -f backend/pom.xml -pl serva-web-app -am compile
# 或 serva-core / serva-infrastructure
```

以退出码判定；编译失败先修复再进入下一个模块。

全部模块完成后：

```bash
mvn -B -f backend/pom.xml clean test
```

- 保留 `Tests run: X, Failures: 0, Errors: 0` 原始输出；
- 测试失败先定位是否由清理引入，不允许跳过测试；
- 全量重扫一遍，确认无新孤化项。

## 输出

报告：清理模块与删除项（文件/行/原因）、豁免项与疑似项、编译与测试原始结果、剩余风险。不执行 git add/commit/push。
