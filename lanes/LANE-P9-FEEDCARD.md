# Lane 任务：FeedCard 巨型组件拆解
## 输入
- worktree：<由编排者创建后填入路径>；分支：feature/refactor-lane-p9-feedcard
- 先读 REFACTORING.md、本文件与 `core-ui/build.gradle.kts`
## 使命背景
改造目的：①影响面可控②增量构建③规则进构建配置④AI 协作友好⑤依赖统一⑥性能可证。FeedCard 是重组热点，必须保稳定跳过。
## 可写范围（清单外交只读）
- `core-ui/src/main/kotlin/com/huanchengfly/tieba/post/ui/widgets/compose/FeedCard.kt`
- 新增 `core-ui/src/main/kotlin/com/huanchengfly/tieba/post/ui/widgets/compose/feed/**`
- `core-ui/src/test/java/**` 仅可新增纯映射/状态函数测试
- `lanes/LANE-P9-FEEDCARD.md`
## 共享禁区（即使需要也不许改，记「待总控处理」）
`settings.gradle.kts`、`libs.versions.toml`、`build-logic/**`、`:app`、其他 core 模块、其他 `feature-*`。
## 任务
1. 拆分 `FeedCard.kt`（约 1109 行）为卡片容器、用户头、媒体区、视频区、操作按钮、骨架屏、预览组件等 200~400 行文件。
2. 所有公开函数名、参数、默认值、行为不变；调用方零修改。
3. 重点检查 media/video lambda 稳定性、`ImmutableList` 传参、 skip 逻辑；不做视觉或交互变化。
4. 可将纯映射函数抽为可测函数，补充 3~5 条测试。
## 执行纪律
拆分独立 commit；测试独立 commit；红线 Eagerly/release/proto/schema/version 不动；`diff --find-renames -w` 审计。
## 完成标准
三道门全绿；`FeedCard.kt` 不超过 500 行；REFACTORING.md 追加拆分映射与重组检查说明。
## 完成动作
分支提交干净即报告完成。不合并、不 push、不碰主线。

## 执行报告（2026-12-05）

- 拆解完成：`FeedCard.kt` 由 1109 行降至 249 行，公开 API 面与 `@JvmName` 保持不变；实现下沉到 `feed/**` internal 组件。
- 拆解过程中发现 `FeedCardPlaceholder` facade 曾在卡片变体抽取时被误删，已恢复；`feedActionButtonCount` 对非数字原始文案保持原样回退。
- 纯映射函数已抽为 `feedActionButtonCount`，计划 4 条断言：empty→null、0→null、12000→1.2W、abc→abc。
- 测试缺口：`:core-ui/build.gradle.kts` 当前没有 `testImplementation(libs.junit.junit)`；该文件不在本 lane 可写清单，因此未越权添加，也未提交无法编译的 JUnit 测试。待总控补依赖后可在 `core-ui/src/test/java` 落上述 4 条纯映射测试。
