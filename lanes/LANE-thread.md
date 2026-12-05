# Lane 任务：thread（最后单独执行）
## 输入
- worktree：<由编排者创建后填入路径>；分支：feature/refactor-lane-t-thread
- 先读 REFACTORING.md、本文件与 `feature-thread/build.gradle.kts`
## 可写范围
- `app/src/main/java/com/huanchengfly/tieba/post/ui/page/thread/**`
- `app/src/main/java/com/huanchengfly/tieba/post/repository/PbPageRepository.kt`
- `feature-thread/**`
- `lanes/LANE-thread.md`
## 共享禁区
同 main lane。
## 基座已预接线
feature-thread 已接 core 与 Destinations KSP `featureThread`；空导出列表在 `com.huanchengfly.tieba.post.feature.thread.navigation`；`:app` 已聚合。proto、PbPage repository、BlockManager 前置适配完成。
## 任务
1. `ThreadPage`/`ThreadViewModel` 与 `PbPageRepository` 迁移；不做巨型文件拆分。
2. 仅迁移 `ThreadPage` 目的地；填充 `FeatureThreadDestinations`。
3. 复杂参数仍走 `ThreadPage` generated destination；跨 feature 调用必须经 RouteRuntime。
4. 不改加载语义、MVI Eagerly、协议参数；app 专属能力用接口解耦并记录「待总控绑定」。
## 纪律 / 完成标准
通用纪律；三道门全绿；报告追加；不合并不 push。
