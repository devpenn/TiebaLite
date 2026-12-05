# Lane 任务：main
## 输入
- worktree：<由编排者创建后填入路径>；分支：feature/refactor-lane-m1
- 先读 REFACTORING.md、本文件与 `feature-main/build.gradle.kts`
## 使命背景
改造目的：①影响面可控②增量构建③规则进构建配置④AI 协作友好⑤依赖统一⑥性能可证。遇取舍选更能兑现上述目的的方案并记录理由。
## 可写范围（清单外交只读）
- `app/src/main/java/com/huanchengfly/tieba/post/ui/page/main/**`
- `app/src/main/java/com/huanchengfly/tieba/post/repository/PersonalizedRepository.kt`
- `feature-main/**`
- `app/src/main/res/values/strings.xml`（仅删除本域已迁条目）
- `app/src/main/res/drawable/**`、`raw/**`、`layout/**`（仅删除本域已迁文件）
- `lanes/LANE-main.md`
## 共享禁区（即使需要也不许改，记「待总控处理」）
`settings.gradle.kts`、`libs.versions.toml`、`build-logic/**`、`:app` 其他文件、`:core-*`、其他 `feature-*`。
## 基座已预接线
- `:feature-main` 已依赖 core-ui/core-api/core-data；KSP Destinations 已配 `featureMain`。
- `feature-main/src/main/java/com/huanchengfly/tieba/post/feature/main/navigation/FeatureMainDestinations.kt` 当前为空列表，合并后必须填充。
- `:app` 已依赖并聚合 `featureMainDestinations`；禁止 lane 改 `:app`。
- 已下沉：StringUtil/DateTimeUtils/HistoryUtil/FollowedForumsCache、SearchThreadBean、BackHandler/LazyLoad、FeatureRoutes。
## 基座 v2 新增
- SharedCompose/FeedCard/NetworkImage/SearchBox/SearchThreadList/Prefs DSL/TextPref、PhotoViewData/PicItem、MainHostRuntime、FeatureRoutes 全量、RouteRuntime ThreadInfo 回调均已落地。
- feature-main 资源已预复制：54 strings、12 drawables、1 raw。页面迁移时把 app `R.*` 切 `FeatureMainR.*`；迁移完成后删除本域重复的 app 资源文件。
- `AggregatedNavGraphs.startRoute` 已固定匹配 `FeatureRoutes.MAIN` 的 featureMain 目的地。
- 依赖已补：Compose/Material/icons、Lottie、ConstraintLayout、SystemUIBarsTweaker、Sketch。
- m1 保留成果已 rebase 到新主线；请在新基线上继续，而非回退移动成果。

## 任务
0. 宿主动作不得 import `:app`：复制/分享/举报/签到改 `HostActionRuntime.copy/share/report/sign`。
1. 18 个 `ui/page/main/**` Kotlin 文件与 `PersonalizedRepository.kt` `git mv` 到 `:feature-main` 同包路径。
2. 精确迁移 3 个目的地：`MainPage`、`NotificationsPage`、`HotPage`（不是 ExplorePage）。
3. 更新 `FeatureMainDestinations.kt`，把 3 个 generated destination 加入列表。
4. 跨域导航全部改 `FeatureRoutes` / `RouteRuntime`；禁止 import 其他 feature 或 `:app` generated destination。
5. 若仍遇 `:app` 专属依赖，建 feature 内接口并记录「待总控绑定」。
## 执行纪律
纯移动与最小适配分别 commit；git mv 保留历史；`diff --find-renames -w` 审计；红线 Eagerly/release/proto/schema/version 不动；Compose 稳定性优先。
## 完成标准
三道门全绿；REFACTORING.md 追加段落；空导出列表不再是空。
## 完成动作
分支提交干净即报告完成。不合并、不 push、不碰主线。

## 执行备注（2026-12-05，停止并移交总控）

已完成引用面审计与 19 个文件的 `R100` 纯移动 commit：`c54e138d`。

补齐 `:feature-main` 现有 catalog 依赖后复跑 `:feature-main:compileDebugKotlin`，仍暴露以下不能在 lane 可写范围内安全解决的问题，因此未进入最小适配提交、未跑三道门：

1. **`:app` 专属共享 UI 组件**：main 源码仍 import/调用 `BlockableContent`、`BlockTip`、`Chip`、`FeedCard`、`EmoticonText`、`ListMenuItem`、`LoadMoreLayout`、`UserHeader`、`VerticalGrid`；定义均仍在 `app/src/main/java/com/huanchengfly/tieba/post/ui/widgets/compose/`。feature 不能依赖 `:app`；复制同名类会造成跨模块重复类并破坏 release，删除 `:app` 原实现或下沉 `:core-ui` 均属共享禁区。
2. **`:app` 专属 API/运行时门面**：`PersonalizedRepository`、`ConcernViewModel`、`NotificationsListViewModel`、`UserViewModel` 仍 import `com.huanchengfly.tieba.post.api.TiebaApi`；该单例仍在 `:app`。`getErrorMessage` 扩展也仍无 `:core-*` 可见定义。需总控下沉 API 注入入口/错误契约，或由 `:app` 绑定 feature 接口。
3. **宿主 composition locals**：`LocalNotificationCountFlow` 与 `LocalDevicePosture` 仍定义在 `MainActivityV2.kt`；main 页面还消费 `:app` 的 `DevicePosture/MainNavigationType/MainNavigationContentPosition`。需总控设计 host/runtime 契约并绑定。
4. **main 专属资源仍在 `:app`**：精确去重后共 63 个 main 引用资源无 `:core-ui` 副本（54 个 string、9 个 drawable；lottie raw 已下沉）；feature library 不能引用 `:app` `R`。
5. **跨域路由契约不足**：main 需要 forum/user/thread/subposts/misc/history/search/settings 约 15 个目的地；`FeatureRoutes` 只提供 main/search/hot/thread-store/login/forum/userProfile/history/web，且 `web` 现有格式与 generated `web_view_page/{initialUrl}` 不一致。`FeatureRoutes`/`RouteRuntime` 属 `:core-ui` 共享禁区。
6. **root start 聚合冲突**：`MainPage` 是 `@RootNavGraph(start = true)`；移走后 `AggregatedNavGraphs.root` 仍使用 `NavGraphs.root.startRoute`，而 `:app` 生成图不再包含 `MainPageDestination`。修正 `:app` 聚合 start 为 feature 导出的 `MainPageDestination` 属 `:app` 共享禁区，按台账约定应由总控合并收口。

结论：任务书“基座已预接线”与当前源码事实不一致；需先由总控完成上述共享基座下沉/绑定与导航聚合修正后重派本 lane。
