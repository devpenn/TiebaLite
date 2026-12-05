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

## 执行备注（2026-12-05，v2 继续执行）

上一轮停止清单已由基座 v2 解决。本分支在 `89eb817a` 纯移动后完成最小适配，报告见 `REFACTORING.md` 的「P8 main lane 适配」。
