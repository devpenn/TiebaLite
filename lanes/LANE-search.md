# Lane 任务：search
## 输入
- worktree：<由编排者创建后填入路径>；分支：feature/refactor-lane-s1
- 先读 REFACTORING.md、本文件与 `feature-search/build.gradle.kts`
## 可写范围
- `app/src/main/java/com/huanchengfly/tieba/post/ui/page/search/**`
- `feature-search/**`
- `app/src/main/res/values/strings.xml`（仅删除本域已迁条目）
- `app/src/main/res/drawable/**`、`raw/**`、`layout/**`（仅删除本域已迁文件）
- `lanes/LANE-search.md`
## 共享禁区
同 main lane。
## 基座已预接线
feature-search 已接 core 与 Destinations KSP `featureSearch`；空导出列表在 `com.huanchengfly.tieba.post.feature.search.navigation`；`:app` 已聚合。SearchThreadBean、StringUtil、DateTimeUtils、BackHandler/LazyLoad 已下沉。
## 基座 v2 新增
- SearchBox/SearchThreadList 及渲染闭包已进入 core-ui；SearchThreadBean、路由契约、BlockManager、TiebaApi facade 已落地。
- search 资源已预复制 21 strings；迁页时 app `R.*` 切 `FeatureSearchR.*`，完成后删除 app 重复资源。
- search/forum/thread/user 跳转必须使用 FeatureRoutes/RouteRuntime；ThreadInfo 或复杂参数走 `RouteRuntime.navigateThread`。
- 依赖已补齐 Compose/Material/icons、Lottie、ConstraintLayout、SystemUIBarsTweaker、Sketch。

## 任务
0. 宿主动作不得 import `:app`：复制/分享/举报/签到改 `HostActionRuntime.copy/share/report/sign`。
1. 8 个 search 文件迁移。
2. 仅迁移 `SearchPage` 目的地；search/forum、search/thread、search/user 为页面函数，随迁不单独生成目的地。
3. 填充 `FeatureSearchDestinations`；对 forum/thread/user 目的地一律用 `FeatureRoutes` / `RouteRuntime`，禁止跨 feature import。
4. 共享 SearchBox/SearchThreadList 已允许从 core-ui 消费；若仍残留 app widget 依赖，先盘点报告，不复制业务实现。
## 纪律 / 完成标准
通用纪律；三道门全绿；报告追加；不合并不 push。
