# Lane 任务：B database/datastore → core-data

## 执行备注

- 2026-12-05：已按任务书完成 database、models/database、DataStore 与 schemas 的纯 `git mv`，移动内容审计均为 `R100` / 增删 0 行。
- 跨模块编译仅在 `HistoryListPage.kt` 两处 `History.extras` 消费点新增只读 `val snapshot` 适配；未改实体可变性、判空语义、默认值或赋值路径。
- 自验通过：`assembleDebug`、`assembleRelease`、`testDebugUnitTest` 全绿；DAO 测试单独 `--rerun-tasks` 复跑也通过；Room 41 schema 在 `:core-data:kspDebugKotlin` 后保持零 diff。
- 本 lane 未合并、未 push；repository 与共享构建配置保持未动。

## 输入

- worktree：<由编排者创建后填入路径>；分支：feature/refactor-lane-b
- 先读 `REFACTORING.md` 了解 P6 前置准备、红线与本 lane 范围。

## 使命背景

改造目的：①影响面可控②增量构建③规则进构建配置④AI 协作友好⑤依赖统一⑥性能可证。`:core-data` 已由总控接入 Room schema、Hilt、DataStore 与 Compose 运行时依赖；本 lane 只做数据层源码物理迁移和最小跨模块编译适配。

## 可写范围（清单外交只读）

- `core-data/src/main/**`
- `core-data/schemas/**`
- 以下源文件从 `app/src/main/**` 纯 `git mv` 到同包路径：
  - `app/src/main/java/com/huanchengfly/tieba/post/database/**`
  - `app/src/main/java/com/huanchengfly/tieba/post/models/database/**`
  - `app/src/main/java/com/huanchengfly/tieba/post/DataStore.kt`
- `app/src/main/java/**` 中仅因跨模块 Kotlin smart-cast 编译失败而新增只读 local snapshot 的最小适配点。
- `lanes/LANE-B.md` 执行备注；`REFACTORING.md` 追加 Lane B 报告。

## 共享禁区（即使需要也不许改，记「待总控处理」）

`settings.gradle.kts`、`gradle/libs.versions.toml`、`build-logic/**`、所有模块 `build.gradle.kts`、`:app` 聚合文件、`repository/**`、网络/API 生产源码、UI 业务逻辑。

## 任务

1. `git mv` 上述 database、实体与 DataStore 文件；保持 package、类名、表名、列名、DataStore 文件名、迁移 SQL、key 和默认值零变更。
2. `git mv app/schemas core-data/schemas`；保留 `com.huanchengfly.tieba.post.database.AppDatabase/39..41.json` 全部历史 JSON。
3. 编译后比对 Room 生成的 41 schema 与迁入 JSON：内容必须无 diff；若生成差异超过换行，停止并报告，不提交 schema 变更。
4. 若跨模块 `var` 属性导致 smart-cast 失败，只允许在调用点新增 `val snapshot = ...` 后用 snapshot 判断和使用；不得把实体字段改成 val、不得改变判空语义、默认值或赋值路径。
5. 不迁移 repository；不重构 DAO 查询；不拆 DatabaseModule；不改 Hilt 注入签名。

## 执行纪律

- 单一变换：纯移动与最小 smart-cast 适配分别 commit；`git diff --find-renames -w` 审计移动文件零变更。
- 红线：Room schema JSON 内容零变更；DataStore 文件名与 key 兼容；Eagerly/release/proto/version.properties 不动。
- 不为通过测试而放宽断言；T3 DAO 测试应原样通过。

## 完成标准

- `./gradlew assembleDebug`、`./gradlew assembleRelease`、`./gradlew testDebugUnitTest` 全绿。
- `git diff --find-renames -w` 显示 database/entity/DataStore 移动内容零变更；schema rename/content 零变更。
- `grep -RnE 'SharingStarted\\.(Eagerly|WhileSubscribed)' app/src/main/java` 仍只允许 Eagerly。
- `REFACTORING.md` 追加 `## Lane B 报告`：动了什么/决策理由/自验结果/待总控处理事项。

## 完成动作

分支提交干净即报告完成。不合并、不 push、不碰主线。
