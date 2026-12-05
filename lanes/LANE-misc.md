# Lane 任务：misc
## 输入
- worktree：<由编排者创建后填入路径>；分支：feature/refactor-lane-x1
- 先读 REFACTORING.md、本文件与 `feature-misc/build.gradle.kts`
## 可写范围
- `app/src/main/java/com/huanchengfly/tieba/post/ui/page/{dialogs,history,hottopic,login,photoview,reply,subposts,threadstore,webview}/**`
- `app/src/main/java/com/huanchengfly/tieba/post/ui/page/MonetTestPage.kt`
- `feature-misc/**`
- `lanes/LANE-misc.md`
## 共享禁区
同 main lane。
## 基座已预接线
feature-misc 已接 core 与 Destinations KSP `featureMisc`；空导出列表在 `com.huanchengfly.tieba.post.feature.misc.navigation`；`:app` 已聚合。
## 基座 v2 新增
- PhotoViewData/PicItem、PhotoView helper、ImageRuntime/PhotoPathRuntime、TiebaApi facade、BlockManager、FeatureRoutes reply/subPosts 已落地。
- misc 资源已预复制 86 strings、3 drawables、1 layout。迁页后 app `R.*` 切 `FeatureMiscR.*`，并删除对应 app 重复资源。
- Reply/SubPosts 跳转用 FeatureRoutes/RouteRuntime；ThreadInfo 复杂快照不丢参数。
- 依赖已补齐 Compose/Material/icons、Lottie、ConstraintLayout、SystemUIBarsTweaker、Sketch。

## 任务
0. 宿主动作不得 import `:app`：复制/分享/举报/签到改 `HostActionRuntime.copy/share/report/sign`。
1. 19 个 misc 页面/ViewModel/Activity 迁移，含 `MonetTestPage`；Activity manifest 注册不改。
2. 11 个目的地：CopyDialog、History、HotTopicDetail、HotTopicList、Login、Reply、SubPosts、SubPostsSheet、ThreadStore、WebView、MonetTest。
3. 填充 `FeatureMiscDestinations`；跨域只用路由契约。
4. PhotoView/WebView 专属资源随迁；系统权限/文件下载等 app 能力用接口解耦并记录「待总控绑定」。
## 纪律 / 完成标准
通用纪律；三道门全绿；报告追加；不合并不 push。

## P8 v3 基座更新（2026-12-05）
- 第一波 main/forum/user/search 已合并；跨域路由 runtime 已收口，`FeatureRoutes` 含 history/threadStore/appTheme/settings/about/followList/hotTopicList/topicDetail。
- misc 可写范围新增：`app/src/main/res/values/strings.xml` 仅删除 misc 已迁条目、`drawable/raw/layout` 仅删除 misc 已迁文件；迁移时 app `R.*` 切 `FeatureMiscR.*`。
- `ThreadItemData/distinctById` 已统一在 `core-ui/ui.models`，不要建立域局部模型。
- `HostActionRuntime` 已支持 copy/share/sign/report/pinShortcut；Reply/SubPosts 复杂导航继续 `RouteRuntime`。
- feature 通用依赖已进 `tieba-android-feature` convention；模块 build 只保留 Hilt 等模块特有依赖与 KSP moduleName。
- 前一波 `SearchPageDestination`/user/forum 兼容导出已删除；不要重建 typealias，跨域一律 route/runtime。

