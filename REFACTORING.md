# TiebaLite 三段式改造记录

本文档是本次重构的唯一总控台账。每阶段记录变换内容、决策理由、自验结果与当前状态。

## 裁决标尺

1. 按“变更边界”物理隔离，缩小改动影响面。
2. 以模块边界换取增量编译收益。
3. 依赖方向与构建红线进入 Gradle 配置。
4. 源文件控制在 AI 协作友好的粒度。
5. 依赖版本只保留一个真相来源。
6. 性能结论必须有前后测量数据。

## 目标架构与模块地图

总控目标为 15 个 Gradle 模块；空壳阶段只注册模块与构建配置，不迁移源码。

| 模块 | 职责 | 后续迁移主体 |
|---|---|---|
| `:core-model` | 纯 Kotlin/Java 业务与通用模型 | `models/`；不依赖 Android |
| `:core-proto` | Wire proto 源与生成代码 | `api/models/protos/`，`app/src/main/protos/` |
| `:core-network` | OkHttp/Retrofit 基础设施、拦截器、签名与转换器 | `api/retrofit/`、`HttpConstant.kt`、签名相关 utils |
| `:core-api` | 按域拆分的 Tieba API 与实现 | `ITiebaApi.kt`、`MixedTiebaApiImpl.kt`、`models/`、`retrofit/interfaces/` |
| `:core-data` | Room、DataStore 与跨域仓库 | `database/`、`repository/`、`DataStore.kt`、`models/database/` |
| `:core-arch` | MVI 与 Compose Activity 基础设施 | `arch/` |
| `:core-ui` | 主题、偏好 DSL、通用 Compose 组件与渲染 | `ui/common/`、多数 `ui/widgets/`、部分 `utils/` |
| `:feature-main` | 主页、动态、通知、历史、热榜、收藏等入口域 | `ui/page/main/`、`history/`、`hottopic/`、`threadstore/` |
| `:feature-forum` | 吧页、吧详情、吧内搜索、规则与帖子列表 | `ui/page/forum/` |
| `:feature-thread` | 帖子详情、回复、楼中楼 | `ui/page/thread/`、`reply/`、`subposts/` |
| `:feature-user` | 用户主页、关注列表、编辑资料、登录 | `ui/page/user/`、`login/` |
| `:feature-search` | 全局与分域搜索 | `ui/page/search/` |
| `:feature-settings` | 设置、账号管理、屏蔽、主题与自动签到配置 | `ui/page/settings/` |
| `:feature-misc` | WebView、图片预览、Monet 测试等低耦合页面 | `webview/`、`photoview/`、`MonetTestPage` |
| `:app` | 壳与聚合：入口、宿主、导航聚合、全局初始化、widget、服务 | `App.kt`、`MainActivityV2.kt`、导航聚合、服务/接收器 |

依赖铁律：`feature-* → core-*`；`core-*` 禁止依赖任何 `feature-*`；`:app` 只做聚合。

## P0 盘点（2026-12-05）

### 当前形态

- 单模块 `:app`，全量源码约 78,254 行；`main` 源文件 1,087 个。
- Android 应用插件 + Kotlin Compose + KSP + Hilt + Wire + Serialization + Parcelize。
- Room schema 位于 `app/schemas/com.huanchengfly.tieba.post.database.AppDatabase/`，当前版本 41，3 个 JSON 共 35,064 bytes。
- Wire proto 位于 `app/src/main/protos/`；稳定配置只包含 `com.huanchengfly.tieba.post.api.models.protos.**`。
- 测试现状仅骨架：`ExampleUnitTest.java` 与 `ExampleInstrumentedTest.java`，无有效动刀路径测试。

### 源码包现状

| 包 | 文件 | 行数 | 去向 |
|---|---:|---:|---|
| `api` | 123 | 12,944 | proto/network/api |
| `arch` | 9 | 569 | core-arch |
| `database` | 8 | 381 | core-data |
| `models` | 20 | 492 | core-model/core-data |
| `repository` | 5 | 342 | core-data |
| `ui` | 199 | 48,225 | core-ui + features |
| `utils` | 70 | 8,574 | 按依赖归属 network/api/data/ui/app |
| `components` | 22 | 1,734 | core-ui 或 feature |
| `activities`/`adapters`/`fragments`/`interfaces` | 23 | 1,572 | app 或 core-ui |
| `services`/`receivers`/`widgets` | 6 | 993 | app |

### 巨型文件拆解映射（后续 P9 执行）

| 文件 | 行数 | 拆解方向 |
|---|---:|---|
| `ThreadPage.kt` | 2,606 | 页面骨架、楼层列表、楼层渲染、互动栏、媒体/文件展示、图片/链接组件分离 |
| `MixedTiebaApiImpl.kt` | 1,747 | P7 先按 API 域拆实现；P9 不再重复拆 |
| `ITiebaApi.kt` | 1,704 | P7 先按 Thread/Forum/User/Search/Message/Upload/Sign/Web/HotTopic 域拆接口 |
| `ThreadViewModel.kt` | 1,305 | Intent reducer、楼层状态、阅读状态、互动操作、媒体处理分离 |
| `ForumPage.kt` | 1,226 | 页面骨架、头部信息、tab 列表、详情区、互动入口分离 |
| `UserProfilePage.kt` | 1,193 | 页面骨架、用户信息、列表容器、关注/资料操作分离 |
| `FeedCard.kt` | 1,129 | 卡片骨架、文本内容、媒体网格、互动栏、广告/特殊类型分离 |
| `App.kt` | 865 | 初始化收敛为显式 Initializer（总控亲自做） |
| `ReplyPage.kt` | 978 | 输入区、表情/附件、上传逻辑、预览分离（归 thread lane 可选） |

### Destinations 路由清单

当前共 34 个 `@Destination` 注解入口（`MainPage` 同时为 root/start 图与页面注解；`SubPostsPage` 同时有 page 与 bottom sheet）。生成路由名默认取 Composable 函数名：

`CopyTextDialogPage`, `ForumPage`, `ForumDetailPage`, `ForumRuleDetailPage`, `ForumSearchPostPage`, `HistoryPage`, `TopicDetailPage`, `HotTopicListPage`, `LoginPage`, `MainPage(root/start)`, `HotPage`, `NotificationsPage`, `ReplyPage(bottom sheet)`, `SearchPage`, `SettingsPage`, `AboutPage`, `AccountManagePage`, `BlockSettingsPage`, `BlockListPage`, `CustomSettingsPage`, `GeneralSettingsPage`, `HabitSettingsPage`, `OKSignSettingsPage`, `AppThemePage`, `SubPostsPage`, `SubPostsSheetPage`, `ThreadPage`, `ThreadStorePage`, `UserProfilePage`, `FollowListPage`, `WebViewPage`, `MonetTestPage`。

约束：迁移源码不改 `@Destination` 参数、style、函数名与导航调用；`:app` 最终聚合 nav graph。

### MVI 与存储盘点

- `BaseViewModel.uiState` 已是 `stateIn(viewModelScope, SharingStarted.Eagerly, initialState)`；仓库内当前 grep 无 `WhileSubscribed`。
- 现有 BaseViewModel 使用点 34 个，覆盖 main/forum/history/hottopic/reply/search/subposts/thread/threadstore/user/settings-block。
- Room 实体与 DAO：Account、Block、Draft、History、SearchHistory、SearchPostHistory、TopForum。
- DataStore 声明在根级 `DataStore.kt`；UI、utils、settings 广泛引用，迁移时必须保留实例文件名与 key。

### 依赖清单与升级判定

当前声明全部收敛在 `gradle/libs.versions.toml`，未发现 build script 内硬编码 Maven 坐标。核心版本：

| 组件 | 当前 | 判定 |
|---|---|---|
| Gradle | 9.9.3 | 已是最新稳定（2026-11-27 build） |
| AGP | 9.5.3 | 当前 9.5 稳定线，保留 |
| Kotlin | 2.4.21 | 当前 2.4 最新稳定；2.5 尚未 stable，禁止跳级 |
| KSP | 2.3.15 | 当前独立版本线，保留 |
| compileSdk | 37 minor 1 | 满足 Compose 1.13；保留 |
| targetSdk | 36 | 保留；升 37 会改变运行时行为，违反行为等价红线 |
| Compose BOM | 2026.11.01 | 当前可用稳定；2026.12.00 依赖镜像/发布缺失，保留 |
| Room | 2.8.5 | 2.x 最新稳定；Room 3 是新包，属破坏性迁移，不并入本次 |
| Wire | 7.2.2 | 7.x 最新稳定；8.x 仅 alpha，禁止 |
| OkHttp | 5.5.1 | 保留 |
| Retrofit | 3.0.0 | 保留 |
| Hilt | 2.61 | 保留 |

### 风险清单

1. 单模块内同名 `R`、`BuildConfig` 与顶层扩展被大量引用；迁移时包路径改动会大面积波及导入。
2. Wire 生成包路径被 Compose stability 配置固定，移动 proto 必须同步 Wire output 与配置，生成类型路径不能变。
3. Room schema 类全名 `com.huanchengfly.tieba.post.database.AppDatabase` 与实体包路径绑定；实体迁移可能改 entity 表名风险为零，但 schema 类名变更会生成新 schema。因此 data 抽取时保留源类全名或单独决策迁移 schema，并做内容比对。
4. DataStore 文件与 key 分布于主题、账号、论坛排序、客户端 ID；实例迁移错误会造成用户配置丢失。
5. Hilt 聚合点和 `ITiebaApi` 巨型接口耦合所有 feature，API 域拆分必须保持注入边界与调用签名。
6. 动态主题通过 `resolveAttribute` 反射式取色，资源收缩必须继续关闭。
7. `MainActivityV2`、导航、widget、服务、utils 存在互相引用；feature 抽取前先明确公共接口与 app 聚合点。
8. 测试几乎为空，直接并行搬移缺少回归抓手；P4 先补 MVI/API/DAO 三条测试。

## 基线三道门（P0 前验证）

| 门 | 结果 | 证据 |
|---|---|---|
| `./gradlew assembleDebug` | PASS | BUILD SUCCESSFUL in 26s |
| `./gradlew assembleRelease` | PASS | BUILD SUCCESSFUL in 5s；R8 执行，`shrinkResources=false` |
| `./gradlew testDebugUnitTest` | PASS | BUILD SUCCESSFUL in 7s（现有测试为骨架） |

## P1 依赖升级（2026-12-05）

### 变换内容

无版本升级变换。核心工具链与业务库已处于 2026-12-05 可用的最新稳定线；未升到 Room 3 或 Wire 8，理由是二者都不是同包兼容升级，跳级会放大爆炸半径。

### 决策理由

1. Kotlin 2.5.0 计划于 2026-12 才进入 final，不提前使用非稳定版本。
2. `targetSdk` 保持 36：compileSdk 只决定编译目标，而 targetSdk 会改变运行时行为；本次第一段只做工程底座，不做行为变更。
3. Compose BOM 保持 2026.11.01：2026.12.00 的 material-navigation 依赖在当前解析源不可用，BOM 本身不能编译通过则不采纳。

## P2 依赖整合（2026-12-05）

### 变换内容

1. 扫描全部 Gradle build script，确认无硬编码 Maven 坐标；所有依赖与插件版本均引用 `gradle/libs.versions.toml`。
2. 对 catalog 每一项做真实使用面检查（排除注释），确认无可删除的死 catalog 声明。
3. 删除 app/root build script 中已废弃的 kapt、Material 3、ButterKnife 与本地 fileTree 注释。

### 自验结果

| 门 | 结果 |
|---|---|
| `./gradlew assembleDebug` | PASS，BUILD SUCCESSFUL in 8s |
| `./gradlew assembleRelease` | PASS，BUILD SUCCESSFUL in 23s |
| `./gradlew testDebugUnitTest` | PASS，BUILD SUCCESSFUL in 4s |

## 当前状态

P0/P1/P2 完成；下一步进入 P3：建立 `build-logic` convention plugin 与 15 个目标模块空壳，随后准备 P4 测试 lane 任务书。
