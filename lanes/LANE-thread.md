# Lane 任务：thread（最后单独执行）
## 输入
- worktree：<由编排者创建后填入路径>；分支：feature/refactor-lane-t-thread
- 先读 REFACTORING.md、本文件与 `feature-thread/build.gradle.kts`
## 可写范围
- `app/src/main/java/com/huanchengfly/tieba/post/ui/page/thread/**`
- `app/src/main/java/com/huanchengfly/tieba/post/repository/PbPageRepository.kt`
- `feature-thread/**`
- `app/src/main/res/values/strings.xml`（仅删除本域已迁条目）
- `app/src/main/res/drawable/**`、`raw/**`、`layout/**`（仅删除本域已迁文件）
- `lanes/LANE-thread.md`
## 共享禁区
同 main lane。
## 基座已预接线
feature-thread 已接 core 与 Destinations KSP `featureThread`；空导出列表在 `com.huanchengfly.tieba.post.feature.thread.navigation`；`:app` 已聚合。proto、PbPage repository、BlockManager 前置适配完成。
## 基座 v2 新增
- ThreadInfo 快照契约保留：core-ui `ThreadRouteRequest.threadInfo` + `RouteRuntime.navigateThread`，宿主绑定生成 ThreadPageDestination。
- SharedCompose/FeedCard/PbContentRender/BlockManager/TiebaApi facade 均已落地。
- thread 资源已预复制 52 strings、1 raw；迁页时 app `R.*` 切 `FeatureThreadR.*`，完成后删除 app 重复资源。
- 依赖已补齐 Compose/Material/icons、Lottie、ConstraintLayout、SystemUIBarsTweaker、Sketch。

## 任务
0. 宿主动作不得 import `:app`：复制/分享/举报/签到改 `HostActionRuntime.copy/share/report/sign`。
1. `ThreadPage`/`ThreadViewModel` 与 `PbPageRepository` 迁移；不做巨型文件拆分。
2. 仅迁移 `ThreadPage` 目的地；填充 `FeatureThreadDestinations`。
3. 复杂参数仍走 `ThreadPage` generated destination；跨 feature 调用必须经 RouteRuntime。
4. 不改加载语义、MVI Eagerly、协议参数；app 专属能力用接口解耦并记录「待总控绑定」。
## 纪律 / 完成标准
通用纪律；三道门全绿；报告追加；不合并不 push。

## P8 v3 基座更新（2026-12-05）
- thread 仍最后单独；第一波 main/forum/user/search 已合并，misc 建议先完成。
- `ThreadItemData/distinctById` 统一在 `core-ui/ui.models`；不要复制 ThreadViewModel 内模型。
- ThreadPage 跨 forum/user 目的地旧兼容已删除，必须 `RouteRuntime.navigateForumSearch`（如已有）/`navigateUserProfile`/`navigateThread`/`navigateWeb`；forum 跳转用 `FeatureRoutes.forum`。
- `HostActionRuntime` 已支持 copy/share/sign/report/pinShortcut；app runtime 已绑定。
- feature 通用依赖已进 `tieba-android-feature` convention；thread build 只保留模块特有依赖与 `featureThread` KSP 参数。
- thread 资源已预复制；迁移时切 `FeatureThreadR.*`，完成后删除 app 对应重复资源。

