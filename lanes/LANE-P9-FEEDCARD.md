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
