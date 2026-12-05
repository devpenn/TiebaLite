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
## 任务
1. 19 个 misc 页面/ViewModel/Activity 迁移，含 `MonetTestPage`；Activity manifest 注册不改。
2. 11 个目的地：CopyDialog、History、HotTopicDetail、HotTopicList、Login、Reply、SubPosts、SubPostsSheet、ThreadStore、WebView、MonetTest。
3. 填充 `FeatureMiscDestinations`；跨域只用路由契约。
4. PhotoView/WebView 专属资源随迁；系统权限/文件下载等 app 能力用接口解耦并记录「待总控绑定」。
## 纪律 / 完成标准
通用纪律；三道门全绿；报告追加；不合并不 push。
