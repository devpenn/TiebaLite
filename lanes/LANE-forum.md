# Lane 任务：forum
## 输入
- worktree：<由编排者创建后填入路径>；分支：feature/refactor-lane-f1（全新，不复用旧分支）
- 先读 REFACTORING.md、本文件与 `feature-forum/build.gradle.kts`
## 可写范围
- `app/src/main/java/com/huanchengfly/tieba/post/ui/page/forum/**`
- `app/src/main/java/com/huanchengfly/tieba/post/repository/{FrsPageRepository.kt,GeneralTabListRepository.kt}`
- `feature-forum/**`
- `app/src/main/res/values/strings.xml`（仅删除本域已迁条目）
- `app/src/main/res/drawable/**`、`raw/**`、`layout/**`（仅删除本域已迁文件）
- `lanes/LANE-forum.md`
## 共享禁区
同 main lane：共享配置、core、其他 feature、`:app` 其他文件。
## 基座已预接线
- feature-forum 已依赖 core-ui/core-api/core-data；KSP Destinations 已配 `featureForum`。
- `feature-forum/src/main/java/com/huanchengfly/tieba/post/feature/forum/navigation/FeatureForumDestinations.kt` 当前为空，合并后必须填充。
- proto 已在 `:core-proto` 生成，包路径不变；SearchThreadBean/ForumGuideBean 等模型已下沉。
- FrsPage/GeneralTabList/PbPage repository 已完成 proto smart-cast 快照适配。
## 基座 v2 新增
- SharedCompose、PbContentRender、FeatureRoutes thread/subPosts/reply、RouteRuntime ThreadInfo 快照回调、BlockManager、TiebaApi core facade 均已落地。
- forum 页面跨域跳转必须改 `RouteRuntime.navigateThread/navigateSubPosts/navigateReply/navigateUserProfile/navigateWeb`；禁止 generated destination import。
- forum 资源已预复制 46 strings；迁页后 app `R.*` 切 `FeatureForumR.*`，并删除对应 app 重复资源。
- 依赖已补齐 Compose/Material/icons、Lottie、ConstraintLayout、SystemUIBarsTweaker、Sketch。
- FrsPage/GeneralTabList repository 仍可按旧任务随迁；当前只依赖 core/API。

## 任务
0. 宿主动作不得 import `:app`：复制/分享/举报/签到改 `HostActionRuntime.copy/share/report/sign`。
1. 12 个 forum 页面/ViewModel 与两个 forum 单域 repository 随迁。
2. 4 个目的地精确迁移：`ForumPage`、`ForumDetailPage`、`ForumRuleDetailPage`、`ForumSearchPostPage`。
3. 填充 `FeatureForumDestinations`；跨域导航只用 `FeatureRoutes` / `RouteRuntime`。
4. repository 若仅依赖 core，可直接随 forum；若暴露跨域共享，记录交总控裁决。
## 执行纪律 / 完成标准
同任务书通用纪律；三道门全绿；REFACTORING.md 追加报告；干净分支报告，不合并不 push。
