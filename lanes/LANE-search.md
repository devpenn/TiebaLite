# Lane 任务：search
## 输入
- worktree：<由编排者创建后填入路径>；分支：feature/refactor-lane-s1
- 先读 REFACTORING.md、本文件与 `feature-search/build.gradle.kts`
## 可写范围
- `app/src/main/java/com/huanchengfly/tieba/post/ui/page/search/**`
- `feature-search/**`
- `lanes/LANE-search.md`
## 共享禁区
同 main lane。
## 基座已预接线
feature-search 已接 core 与 Destinations KSP `featureSearch`；空导出列表在 `com.huanchengfly.tieba.post.feature.search.navigation`；`:app` 已聚合。SearchThreadBean、StringUtil、DateTimeUtils、BackHandler/LazyLoad 已下沉。
## 任务
1. 8 个 search 文件迁移。
2. 仅迁移 `SearchPage` 目的地；search/forum、search/thread、search/user 为页面函数，随迁不单独生成目的地。
3. 填充 `FeatureSearchDestinations`；对 forum/thread/user 目的地一律用 `FeatureRoutes` / `RouteRuntime`，禁止跨 feature import。
4. 共享 SearchBox/SearchThreadList 已允许从 core-ui 消费；若仍残留 app widget 依赖，先盘点报告，不复制业务实现。
## 纪律 / 完成标准
通用纪律；三道门全绿；报告追加；不合并不 push。
