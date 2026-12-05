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

## P3 构建脚手架（2026-12-05）

### 变换内容

1. 新增 `build-logic` included build，使用 precompiled convention plugin：
   - `tieba-android-app`：app 统一 compileSdk 37.1/minSdk 24/JVM 17/Compose 稳定配置，并锁定 release `isMinifyEnabled=true`、`isShrinkResources=false`。
   - `tieba-android-library`：Android library 统一 SDK/JVM/release 不收缩。
   - `tieba-android-compose-library`：library + Compose + 全局 stability 配置。
   - `tieba-kotlin-jvm`：纯 Kotlin 模块 JVM 17。
   - `tieba-room`：library + KSP，并将 `room.schemaLocation` 固定到模块 `schemas/`。
2. 注册目标 15 个模块：`:app`、7 个 core、7 个 feature。空壳只带构建配置与最小依赖，不迁移生产源码。
3. `:app` 改为应用 `tieba-android-app`；本地保留 version/signing/targetSdk/proguard 聚合配置。
4. `core-proto` 阶段只建 Android Compose shell 并暴露 Wire runtime；Wire plugin 待 P6 proto 源真正迁入同一 commit 启用，避免空 Wire source task 失败。
5. 为 P4 预置共享测试依赖：coroutines-test、Room-testing、Robolectric、AndroidX test core；三条 lane 只写测试源码，不再触碰 build 文件。

### 决策理由

1. 空壳先注册模块而非注册空依赖图，尽早暴露 plugin/SDK/namespace 问题。
2. `:core-proto` 暂不启用 Wire plugin：空 `src/main/protos` 会让 `generate*Protos` 以 “no sources” 失败；添加假 proto 会违反 proto 零变更红线，因此把 plugin 启用与真实文件迁移绑定。
3. 测试依赖由总控先行收敛，lane 保持文件所有权单一，避免并行分支改共享 build script。

### 自验结果

| 门 | 结果 |
|---|---|
| `./gradlew projects` | PASS，15 个主仓模块 + `build-logic` included build |
| `./gradlew assembleDebug` | PASS，BUILD SUCCESSFUL in 1m46s |
| `./gradlew assembleRelease` | PASS，BUILD SUCCESSFUL in 2m47s；R8 执行，`shrinkResources=false` |
| `./gradlew testDebugUnitTest` | PASS，BUILD SUCCESSFUL in 1m55s（预置测试依赖后） |
| MVI grep | 只命中 `BaseViewModel` 与 `MainActivityV2` 的 Eagerly，无 WhileSubscribed |
| proto/schema diff | `git diff --exit-code -- app/src/main/protos app/schemas` 为空 |

### 当前模块状态

所有新模块均为空壳，未影响 `:app` 生产源码行为。`:core-api` 依赖 `:core-proto` 与 `:core-network`，feature shell 依赖 `:core-ui`；这只是目标边界，生产源码仍在 `:app`，将在后续绞杀式迁移。

## 当前状态（2026-12-05 接续总控）

**P8 六域全部完成并已合并，App 初始化抽取已完成，P9 尚未派发。**

1. P8 六域 lane 已收口，`misc`/`thread` 也已 integrate；总控收口 commit 为 `724072f8`。
2. App 运行时初始化绑定已由 `6782e1a0` 抽取到独立初始化层；该工作不再作为 P9 APP-INITIALIZER lane 的主体。
3. 前任总控在处理 `MiscPostCard` 去重时上下文耗尽，留下 stash 与未跟踪的 `core-ui` 新组件；接续总控已恢复并补齐该 WIP，独立提交为 `60f9fa54`，删除 `MiscPostCard` 与 app 侧死代码，统一使用 `core-ui` 的 `ThreadPostCard` / `SubPostItemData`。
4. 接续 WIP 三道门全绿：`assembleDebug` PASS（25s）、`assembleRelease` PASS（2m2s，R8 执行且资源收缩关闭）、`testDebugUnitTest` PASS（11s）；Eagerly、proto/Room schema/version、feature→app 审计干净。
5. 六份 `LANE-P9-*.md` 已按源码事实核验并提交；P9 可派发，等待编排者分配 worktree / 分支。

## P4 测试 lane 合并（2026-12-05）

### 变换内容

1. 按依赖与任务顺序合并 `feature/refactor-lane-t1`、`feature/refactor-lane-t2`、`feature/refactor-lane-t3`，均为独立 merge commit。
2. 保留三条 lane 报告与其自验数据；共享文件冲突只在 `REFACTORING.md`，按“既有主线内容 + lane 报告追加”解决。
3. 合并门首跑发现 Lane T1 的 replay 断言在跨线程记录尚未落袋时立即读取，存在测试竞速；新增 `awaitViewModelWork { receivedIntents.size == 1 }`，只修测试时序，不修改生产语义。
4. T2 模型映射测试覆盖 Wire、Retrofit JSON、Web JSON 与 `ApiResult`；T3 覆盖 `AccountDao` 与 `HistoryDao`。

### 决策理由

1. `local.properties` 仍不入库；lane 使用命令级 `ANDROID_HOME` 是合理的本机环境注入，不固化本地路径。
2. `HotTopicBean` 私有嵌套字段暂不改动：P4 只补测试，不改生产行为；该项移入 P7 API 治理决策清单。

### 自验结果

| 门 | 结果 |
|---|---|
| `./gradlew assembleDebug` | PASS |
| `./gradlew assembleRelease` | PASS；R8 执行，`shrinkResources=false` |
| `./gradlew testDebugUnitTest` | PASS；修复 T1 测试竞速后全绿 |
| proto / Room schema diff | 干净 |
| 可写范围外 lane diff | 编排者验收为 0 |

### 待 P7 处理

`HotTopicBean.TopicInfoRetBean` 与 `TopicInfoRetExtraBean` 嵌套字段 private 且无 getter，测试只能反射核对。P7 拆 API 时补充只读访问器或转数据模型，并保证 Gson 映射与行为等价。

## P5 common/model 抽取（2026-12-05）

### 变换内容

1. `:core-model` 从空壳转为纯 JVM 模块，依赖 Gson 与 kotlinx-serialization。
2. 纯 common 迁入：`Consts.kt`、`GsonUtil.java`、`String/File.fromJson`、`Any.toJson`。原包路径全部保留。
3. 纯 domain model 迁入：`BaseBean`、`DislikeBean`、`EmoticonCache`、`ErrorBean`、`ForumHistoryExtra`、`HistoryForumItem`、`MyInfoBean`、`SignDataBean`、`ThreadHistoryInfoBean`、`WebBaseBean`。
4. `:app` 增加 `implementation(project(":core-model"))`；所有消费方继续使用原 import，无需大面积改包。

### 决策理由

1. 不新增独立 `:core-common`，把纯 common 放入 `:core-model`，维持 15 模块目标并避免微小模块碎片化。
2. Android/Compose/Room 专用模型继续留在 `:app`：`PermissionBean`、`PhotoInfoBean`、`PhotoViewBean/Data` 与 `models/database/**` 后续分别归 UI/data 边界处理。
3. proto 物理抽取的先行实验显示：生成类一旦进入另一个 Kotlin module，跨模块 public `var` 属性会禁止 smart cast，`ThreadViewModel` 等 78k 行消费面会被迫大改。因此 proto 抽取推迟到 API 域治理后，P6 Lane-A 先做纯 API model。
4. 移动文件 `git diff --find-renames -w` 审计为 100% rename/content unchanged。

### 自验结果

| 门 | 结果 |
|---|---|
| `./gradlew assembleDebug` | PASS |
| `./gradlew assembleRelease` | PASS，BUILD SUCCESSFUL in 2m54s；R8 执行，`shrinkResources=false` |
| `./gradlew testDebugUnitTest` | PASS，BUILD SUCCESSFUL in 8s |
| `grep -R '^import (android|androidx)' core-model/src/main` | 无 Android/AndroidX import |

## P6 lane 前置准备（2026-12-05）

1. `:core-api` 接入 `:core-model` 与 AndroidX annotation，可承接纯 API model。
2. `:core-data` 接入 `:core-model`、Hilt、Room、DataStore、Compose runtime/UI；Room schema 位置保持 convention 配置。
3. `:app` 预先依赖空的 `:core-api` 与 `:core-data`，Lane 移动源码前后均不产生重复类。
4. 添加 catalog `compose-runtime` 与 `compose-ui`，仅服务 `:core-data` 的 DataStore Compose helper。
5. 编写 `lanes/LANE-A.md` 与 `lanes/LANE-B.md`；lane 只做纯移动和最小 smart-cast 适配，不改共享 build 文件。

## P6 双 lane 合并（2026-12-05）

### 变换内容

1. Lane A 迁入 30 个 API 纯模型到 `:core-api`，全部 `R100`，原包路径不变。
2. Lane B 迁入 database、entities、DataStore 与 Room schema 到 `:core-data`；`app/schemas` 变为 `core-data/schemas`，AppDatabase 39/40/41 全保留且 41 生成内容零 diff。
3. Lane B 只在 `HistoryListPage.kt` 两处增加只读 local snapshot，以保持跨模块判空与后续解析使用同一值；不改实体可变性。

### 决策理由

1. Lane A 只移动不会引发消费侧 smart-cast 大改的稳定子集；8 个暂缓候选交 P7。
2. Lane B 保持 Room 类全名、DataStore 名称/key、迁移 SQL 与默认值不变，`:app` 通过原包消费，避免行为面扩大。

### 自验结果

| 门 | 结果 |
|---|---|
| `./gradlew assembleDebug` | PASS，BUILD SUCCESSFUL in 1m9s |
| `./gradlew assembleRelease` | PASS，BUILD SUCCESSFUL in 2m29s；R8 执行，`shrinkResources=false` |
| `./gradlew testDebugUnitTest` | PASS，BUILD SUCCESSFUL in 14s |
| proto/schema red line | schema 已物理迁至 `:core-data`，生成内容零 diff |

### P7 待处理清单

1. `CommonResponse.kt`、`MessageListBean.kt`、`PicPageBean.kt`、`web/ForumBean.java` 依赖 `:app` adapter 或 `ForumPageBean`。
2. `GetUserBlackInfoBean.kt` 依赖 `PermissionListBean`；`SubFloorListBean.kt` 依赖 `ThreadContentBean`。
3. `ThreadStoreBean.kt` 需要 `javax.annotation.concurrent.Immutable` classpath 裁决。
4. `SignResultBean.kt` 试移曾造成 19 处消费侧 public API smart-cast 错误，需在 API DTO/访问器治理中处理。
5. `HotTopicBean` 私有嵌套字段需只读访问器或 DTO 化。
6. repository 仍在 `:app`，后续与 API 域治理一起裁决归属。

## P7 API 治理重新评估（2026-12-05）

### 结论

1. `ITiebaApi` 有 124 个方法声明、`MixedTiebaApiImpl` 有 125 个 override（含重载），不能按注释或行号做机械切段。首次按连续行抽取 Feed/Interaction/Forum 三段的实验暴露了注释边界和重载边界误差，已完整回滚，不提交错误变换。
2. proto 物理抽取继续推迟：独立 module 后跨模块 public `var` 属性禁止 smart cast，已在 P5/P6 两次验证。必须先完成 API 域接口拆分并让消费方只依赖域接口，或按域收敛为 `val` DTO/只读访问器。
3. P7 安全路径应是“先 AST/签名级清单 → 域接口契约 → 域实现委托”，不能在 78k 行消费面未隔离前直接移动生成 proto。
4. Hilt 注入点 `TiebaApi -> ITiebaApi -> MixedTiebaApiImpl` 当前保持不变。

### 待 P7 后续执行

1. 按 124/125 签名清单建立精确方法归属表，处理重载签名。
2. 先治理 Lane A 的 8 个暂缓模型与 `HotTopicBean` 私有字段。
3. 再拆 `ThreadApi/ForumApi/UserApi/SearchApi/MessageApi/WebApi/UploadApi` 契约与对应委托实现。

## arch/ui 首轮抽取（2026-12-05）

### 变换内容

1. `:core-arch` 迁入纯 MVI：`BaseViewModel`、`PartialChange`、`UiIntent`、`UiState`、`UiEvent`、`ComposeHolder`；全部 `R100`，包路径不变。
2. `:core-ui` 迁入窗口尺寸类与主题基础原语：`Color`、`Shape`、`Type`、`windowsizeclass/**`；全部 `R100`，包路径不变。
3. `:app` 接入 `:core-arch` 与 `:core-ui`。

### 决策理由

1. `BaseComposeActivity`、`GlobalEvent`、`arch/Extensions` 仍依赖 `:app` 的 `BaseActivity`、主题、账号、媒体选择与工具扩展；为避免 `core -> app` 循环，暂留 `:app`。
2. `TonalPalette/DynamicTonalPalette` 是 `internal`，跨 module 后不可访问；已回退到 `:app`。只有在主题整域一起迁移或显式开放 public API 时才能抽取。

### 自验结果

| 门 | 结果 |
|---|---|
| `./gradlew assembleDebug` | PASS |
| `./gradlew assembleRelease` | PASS，BUILD SUCCESSFUL in 2m14s；R8 执行，`shrinkResources=false` |
| `./gradlew testDebugUnitTest` | PASS，BUILD SUCCESSFUL in 13s |

## P8 settings 前置检查（未完成抽取）

settings 域有 11 个页面源文件，但仍反向依赖 `:app` 的账号工具、主题工具、更新器、自定义主题对话框与通用 Compose 组件（`Avatar/Toolbar/Dialogs/Scaffold/Switch` 等）。其中 `Toolbar/Dialogs` 还引用 `:app` 的 `R` 与 `ExtendedTheme`。直接 `git mv` settings 会造成 `:feature-settings -> :app` 循环，违反依赖铁律。

因此本轮不伪造 settings 抽取完成。P8 第一步必须先做 core-ui/common 基座抽取，或将对应资源与主题 provider 一并下沉；随后 settings 页面才可安全进入 `:feature-settings`。

## 编排者顺序重排（2026-12-05）

1. 先串行完成基座下沉、settings 验证抽取、P8 lane 任务书；P8 feature lane 纯移动且不碰 API 类型。
2. P8 合并后再串行执行 P7 API 域治理，避免与 feature 移动同一批 ViewModel 调用点产生合并冲突。
3. P7 完成后再派 P9 巨型文件 lane，随后 P10-P12。

P7 正式执行纪律已补入风险清单：不能按注释/行号盲切，必须先生成方法签名、重载边界与调用面清单，再拆域契约和委托实现。

## 基座下沉第一轮（2026-12-05）

### 变换内容

1. `:core-ui` 迁入 `Scaffold`、`Switch`、`Swipeable` 及同文件 internal 基元；`SwipeableState.minBound/maxBound` 放宽为 public 以保留跨模块消费语义。
2. `:core-ui` 整组迁入 Compose 主题：`Theme`、`ExtendedColors`、`ThemeExtensions`、`TonalPalette`、`DynamicTonalPalette`、`ThemeUtils`、theme interfaces、主题 attrs、`Color.darken`。
3. 新增 `ThemeRuntime` + `ThemeClassifier/ThemeColorResolver` 边界；`:app` 在 onCreate 注入既有 `ThemeDelegate/ThemeUtil` 状态，core-ui 不依赖 `:app`。
4. `:core-arch` 迁入 `GlobalEvent` 与 `PickMediasRequest` 契约。
5. `:core-data` 迁入 `DatabaseUtil`、`AppScope`、`AccountUtil`；新增 `DataRuntime` 和 `AccountAuthGateway`。`:app` 通过 Hilt 构造的 `AccountAuthGatewayBridge` 提供既有 TiebaApi/Sofire 能力。
6. `AppUpdater` 暂留 `:app`：它依赖 BuildConfig、GitHub 网络流程、安装 FileProvider 与宿主包名；强行下沉要引入 4 类宿主接口，收益低于 settings 局部解耦成本。后续 settings 移动时对 About 页用 `AppUpdateChecker` 接口解耦。

### 自验结果

| 门 | 结果 |
|---|---|
| `./gradlew assembleDebug` | PASS |
| `./gradlew assembleRelease` | PASS；R8 执行，`shrinkResources=false` |
| `./gradlew testDebugUnitTest` | PASS |
| 修复 | app 侧 `calcStatusBarColor` 文件改名，消除与 core-ui `ColorUtilsKt` 的 R8 duplicate class |

### 剩余 settings 阻塞

settings 页面仍依赖尚未下沉的 `Dialogs`、`Toolbar`、`Avatars`、资源图标/文案、`CustomThemeDialog` 与少量 activity 导航。基座第一轮已打通 theme/runtime/account 边界，但不能在上述资源组件仍反向依赖 `:app` 时移动 settings；下一轮必须继续串行下沉或建立资源/DI 边界。

## 编排者粒度裁决执行（2026-12-05）

### 裁决原则

1. core-ui 粒度：只下沉 ≥2 个业务域共用组件；settings 专用组件随 `:feature-settings`。`Dialogs/Toolbar/Avatars` 实测分别被 forum/main/reply/settings/thread/user/webview 等多域引用，因此下沉。`CustomThemeDialog` 仅 settings 使用，留待随 feature-settings。
2. 资源策略：本轮选择“资源随组件下沉”。原因是对外 API 更简单、调用方无需逐个传图标/文案；已把组件实际引用的 strings/colors/drawables 迁入 `:core-ui`，并从 `:app` 移除同名声明以避免资源冲突。
3. 导航：本轮不动 Destinations。Toolbar 的登录路由通过 `RouteRuntime.onNavigateLogin` 解耦，`:app` 在 nav host 初始化时注入 `LoginPageDestination`；settings 页面路由留给 feature-settings 抽取时按多模块 Destinations 迁移。

### 第二轮下沉变换

1. 迁入共享组件：`Dialogs`、`Toolbar`、`Avatars`、`Menu`、`Dividers`、`TextFields`、`TextWithMinWidth`、`AnyPopDialog`、`ListPicker`、`TimePicker`、`WheelPicker`。
2. 迁入共享资源：返回/新增账号/切换账号/确认取消/选中占位等文案，头像占位色，返回图标，launcher adaptive icon 相关资源。
3. 新增 `LocalWindowSizeClass` 到 `:core-ui`，`BaseComposeActivity` 保留兼容属性，既有业务调用无需批量改导入。
4. 新增 `RouteRuntime/HostUiRuntime`；`:app` 注入登录导航与状态栏颜色变换，避免 core-ui 反向依赖 app。
5. `AccountNavIcon` 保持原签名，登录路由由 host runtime 注入。

### 第二轮自验

| 门 | 结果 |
|---|---|
| `./gradlew assembleDebug` | PASS |
| `./gradlew assembleRelease` | PASS，BUILD SUCCESSFUL in 2m23s；R8 执行，`shrinkResources=false` |
| `./gradlew testDebugUnitTest` | PASS，BUILD SUCCESSFUL in 14s |
| Eagerly grep | `BaseViewModel` 与 `MainActivityV2` 均 Eagerly，无 WhileSubscribed |
| proto/schema/version diff | 干净 |
| core→app 依赖 | 无 |

## Lane T1 报告

### 动了什么

- 新增 `app/src/test/java/com/huanchengfly/tieba/post/arch/BaseViewModelTestFixtures.kt`：纯 JVM 复用夹具、队列式 test Main、记录式 `PartialChangeProducer`、最小业务 State/Intent/PartialChange/Event，以及只读读取 `_intentFlow.subscriptionCount` 的 hook。
- 新增 `app/src/test/java/com/huanchengfly/tieba/post/arch/BaseViewModelFlowTest.kt`：覆盖构造期 Init 被 Eagerly 保留（测试不先订阅 `uiState`）、Intent → PartialChange → reduce → State、相同 State 去重且不同 State 更新、非空事件观察且 null 不发射、早期发射后 `_intentFlow` replay=0。
- 勾补 `lanes/LANE-T1-MVI.md` 执行备注；生产源码、共享构建文件、proto、Room schema、version.properties 均未改动。

### 决策理由

1. 测试夹具不替换生产链路的 `Dispatchers.IO`，让 Eagerly、`MutableSharedFlow(replay=0)`、`flowOn(IO)`、`scan`、`distinctUntilChanged`、事件零缓冲 emit 都走真实组合。
2. `stateIn(Eagerly)` 在 JVM 测试中同步启动 upstream；生产链路固定 `flowOn(IO)` 后，若让构造期 `send` 与 IO 侧订阅竞速，测试结果取决于 JVM 线程时序。夹具因此先等待 `_intentFlow.subscriptionCount >= 1`，再放行构造期 `send`，用确定性顺序锚定“Eagerly 保留 Init”的业务语义；测试始终没有先手动订阅 `uiState`。
3. replay=0 不通过放宽 replay 缓冲来验证，而是让 late subscriber 只收到后续 intent、收不到构造期 Init；断言同时覆盖 producer 收到的完整 intent/change 序列和最终业务 state。

### 自验结果

| 门 | 结果 |
|---|---|
| `ANDROID_HOME="$HOME/Library/Android/sdk" ./gradlew :app:testDebugUnitTest --tests 'com.huanchengfly.tieba.post.arch.*'` | PASS，5 tests / 5 passed |
| `ANDROID_HOME="$HOME/Library/Android/sdk" ./gradlew assembleDebug` | PASS，BUILD SUCCESSFUL |
| `ANDROID_HOME="$HOME/Library/Android/sdk" ./gradlew assembleRelease` | PASS，R8 执行；只有 Compose mapping tokenization warning |
| `ANDROID_HOME="$HOME/Library/Android/sdk" ./gradlew testDebugUnitTest` | PASS |
| MVI grep | 仅 `MainActivityV2.kt` 与 `arch/BaseViewModel.kt` 命中 `SharingStarted.Eagerly`；无 `WhileSubscribed` |
| 共享禁区 diff | `app/src/main/protos`、`app/schemas`、`version.properties`、共享构建文件均为空 diff |

### 待总控处理事项

无共享禁区修改。本机 worktree 缺少 `local.properties`，三道门通过临时 `ANDROID_HOME=$HOME/Library/Android/sdk` 执行；是否为本仓固化 SDK 定位由总控决定。

## Lane T2 报告

### 动了什么

新增 `app/src/test/java/com/huanchengfly/tieba/post/api/ApiModelMappingTest.kt`，共 7 个测试，全部使用测试内字面量 fixture，不访问外部文件和真实百度接口。补充 `lanes/LANE-T2-API.md` 执行备注；未改共享构建配置、`:app` 生产源码、proto、schema、release 配置和 `version.properties`。

覆盖三类映射：`PbPageResponse` 通过 Wire `ADAPTER` encode/decode round-trip，校验 error、forum、page 及 proto3 默认值；`SearchThreadBean` 用与 `RetrofitTiebaApi` 相同的 kotlinx.serialization 配置解析，校验关键字段、默认值与可空语义；`HotTopicBean` 用 Gson 解析，校验 web 包装状态与嵌套 topic 数据；`ApiResult` 校验成功载荷、转换异常、原有 Failure 错误对象与 `Deferred.getData` 语义。

### 决策理由

选择 `PbPageResponse`、`SearchThreadBean`、`HotTopicBean` 分别代表 Protobuf、Retrofit JSON 和 Web JSON 三条协议路径。JSON 解析配置从 `RetrofitTiebaApi` 复制到测试，避免引入网络客户端或 Android 初始化依赖。`ApiResult` 重点验证异常身份和载荷身份，防止包装器吞异常或静默改值。

### 自验结果

| 门 | 结果 |
|---|---|
| `./gradlew :app:testDebugUnitTest --tests 'com.huanchengfly.tieba.post.api.*'` | PASS，7 tests / 0 failures / 0 errors |
| `./gradlew assembleDebug` | PASS，BUILD SUCCESSFUL in 8s |
| `./gradlew assembleRelease` | PASS，BUILD SUCCESSFUL in 22s |
| `./gradlew testDebugUnitTest` | PASS，BUILD SUCCESSFUL in 12s |
| `git diff --exit-code -- app/src/main/protos app/schemas` | PASS，diff 为空 |

### 待总控处理

`HotTopicBean.TopicInfoRetBean` 与 `TopicInfoRetExtraBean` 的嵌套字段为 private 且未提供 getter，测试只能通过反射核对映射。建议后续抽取 proto/network/api 模块时统一补充只读访问器或转为数据模型；本次按红线不改生产源码。

## Lane T3 报告

执行日期：2026-12-05。

### 动了什么

1. 新增 `app/src/test/java/com/huanchengfly/tieba/post/database/AppDatabaseFixture.kt`：Robolectric 4.18.1 + Room `inMemoryDatabaseBuilder` 夹具，显式使用系统 `Application` 和 SDK 34，测试后关闭内存库，不访问磁盘数据库。
2. 新增 `AccountDaoTest`：覆盖 `insert`、`getById/getByUid`、`upsertByUid` 首次插入与更新、`deleteByUid`；断言生成主键、uid 业务键、完整 `Account` 字段和按 id 升序的列表。
3. 新增 `HistoryDaoTest`：覆盖 `upsert` 首次插入、按 `data` 业务键更新、`insert`、`getByData/getAll/getByType`、`getFlowByType(...).first()`、`deleteById/deleteAll`；断言主键、count 递增、timestamp 语义、完整 `History` 字段和 `ORDER BY timestamp DESC, count DESC` 顺序。
4. 在 `lanes/LANE-T3-DAO.md` 追加执行备注，不改任务定义。

### 决策理由

1. 测试只依赖 P3 已预置的 Robolectric、coroutines-test、Room-testing 和 AndroidX test core；单测 classpath 没有 AndroidX ext-junit，因此复用 Robolectric runner，避免触碰共享 build 配置。
2. `HistoryDao.upsert` 内部使用 `System.currentTimeMillis()`，用例记录调用前后时间区间断言，而不是将不确定时间硬编码进完整实体；新增记录输入使用默认 id，模拟真实新记录路径。
3. 不为示例字段只做非空判断，两个 DAO 均使用 Room 返回实体与构造期望实体做 data class 全字段比较，可暴露列映射和默认值回归。
4. 保持生产源码、实体、DAO、Room schema JSON、release 配置和 `version.properties` 零变更。

### 自验结果

| 门 | 结果 |
|---|---|
| `ANDROID_HOME=$HOME/Library/Android/sdk ./gradlew :app:testDebugUnitTest --tests 'com.huanchengfly.tieba.post.database.*'` | PASS，`AccountDaoTest` 2 条、`HistoryDaoTest` 1 条，0 skipped |
| `ANDROID_HOME=$HOME/Library/Android/sdk ./gradlew assembleDebug` | PASS |
| `ANDROID_HOME=$HOME/Library/Android/sdk ./gradlew assembleRelease` | PASS，R8 执行 |
| `ANDROID_HOME=$HOME/Library/Android/sdk ./gradlew testDebugUnitTest` | PASS |
| `git diff --exit-code -- app/schemas` | PASS，无 diff |

### 待总控处理

- 无共享禁区变更，无需总控补刀。
- 本 worktree 本地缺 `local.properties`；执行时用命令级 `ANDROID_HOME` 提供路径，未创建/提交该文件。合并后如总控 CI 无 SDK 环境变量，需要由总控环境配置解决。

## Lane A 报告

### 动了什么

1. 按白名单将 30 个 API 纯模型源文件从 `:app` 的 `api/models/**` 纯 `git mv` 到 `:core-api` 同包路径：根包 19 个 Kotlin 文件和 3 个 Java 文件、`web` 包 3 个 Kotlin 文件和 5 个 Java 文件。
2. 所有移动文件保持原 package、类名、字段、序列化注解与继承关系；`:core-api` 现有依赖已覆盖 Gson、kotlinx-serialization、core-model、AndroidX annotation。
3. 仅追加 `lanes/LANE-A.md` 执行备注与本报告；未改共享构建文件、测试、proto/schema、`version.properties`、API interface/impl、adapter 和拦截器。
4. 白名单中 8 个候选暂缓：`CommonResponse.kt`、`MessageListBean.kt`、`PicPageBean.kt`、`web/ForumBean.java` 依赖仍在 `:app` 的 adapter 或 `ForumPageBean`；`GetUserBlackInfoBean.kt`、`SubFloorListBean.kt` 依赖仍在 `:app` 的同包模型；`ThreadStoreBean.kt` 依赖当前 `:core-api` classpath 没有的 `javax.annotation.concurrent`；`SignResultBean.kt` 触发消费侧跨模块 public API smart cast 编译失败。

### 决策理由

1. “纯模型”不仅要求自身无 Android/Compose/App import 且 Kotlin 无 `var` 属性，还必须保证移动后不把 `:app` 专属依赖带入 `:core-api`，也不迫使 78k 行消费面修改 smart-cast 写法。因此只移动编译与全部消费语义都验证通过的子集。
2. `SignResultBean` 首次试移导致 `OKSignWorker` 与 `ForumViewModel` 出现 19 处跨模块 public API property smart cast 错误，随即原样 `git mv` 回 `:app`，不做访问器改造、局部变量改写或业务修复，交由 API 域治理处理。
3. adapter、`ForumPageBean`、`PermissionListBean`、`ThreadContentBean` 及 `javax.annotation.concurrent` 依赖超出本 lane 可写清单；相关候选保持原位，避免为搬运模型夹带额外源码迁移或改共享构建配置。
## Lane B 报告

执行日期：2026-12-05。

### 动了什么

1. 将 `app/src/main/java/com/huanchengfly/tieba/post/database/**`、`models/database/**` 与 `DataStore.kt` 纯 `git mv` 到 `core-data/src/main/java` 的同包路径。
2. 将 `app/schemas` 纯 `git mv` 为 `core-data/schemas`，保留 AppDatabase 39/40/41 历史 JSON。
3. `HistoryListPage.kt` 两处跨模块读取 `History.extras` 的消费点新增只读 `val snapshot`，让 null 判断与后续 JSON 解析使用同一 snapshot。
4. 在 `lanes/LANE-B.md` 追加执行备注。

### 决策理由

1. 保持原 Kotlin package、类名、表列定义、DataStore 名称/key、迁移 SQL 与默认值不变，让 `:app` 通过既有全限定名继续消费数据层 API，避免扩大跨模块适配面。
2. 不迁移 repository、不改 DAO、不拆 DatabaseModule、不改 Hilt 注入签名；共享构建配置全部保持只读。
3. 仅把 public API 跨模块后失去 smart-cast 能力的两处调用点改为 local snapshot，这是任务书允许的最小编译适配；不把实体字段改成 `val`，也不改变判空语义。

### Lane B 自验结果

| 门 | 结果 |
|---|---|
| `ANDROID_HOME=$HOME/Library/Android/sdk ./gradlew assembleDebug` | PASS，BUILD SUCCESSFUL |
| `ANDROID_HOME=$HOME/Library/Android/sdk ./gradlew assembleRelease` | PASS，R8 执行，Compose mapping 仅有既有 tokenization warning |
| `ANDROID_HOME=$HOME/Library/Android/sdk ./gradlew testDebugUnitTest` | PASS，16 tests / 0 failures / 0 errors / 0 skipped |
| `git diff --cached --name-status --find-renames` | 30 个移动全部为 `R100`，无低相似度 rename |
| `git diff --cached --find-renames -w`（仅移动路径） | 0 insertions / 0 deletions |
| `grep -RnE '^import (android\.|androidx\.compose\.runtime|com\.huanchengfly\.tieba\.post\.App)' core-api/src/main` | 无结果 |
| 共享禁区 diff | 空；proto/schema diff 为空 |

### 待总控处理

- 8 个暂缓模型按上述依赖/smart-cast 原因保留在 `:app`。后续 API 域治理需先裁决 adapter 归属、同包模型依赖闭包、annotation classpath 注入或 DTO/smart-cast 消费面改造，再继续物理抽取。
- 本机 worktree 缺 `local.properties`，三道门用命令级 `ANDROID_HOME=$HOME/Library/Android/sdk` 提供 SDK 路径；该文件未创建、未提交。
| `ANDROID_HOME=$HOME/Library/Android/sdk ./gradlew assembleDebug` | PASS，BUILD SUCCESSFUL in 1m37s |
| `ANDROID_HOME=$HOME/Library/Android/sdk ./gradlew assembleRelease` | PASS，BUILD SUCCESSFUL in 4m03s；R8 执行 |
| `ANDROID_HOME=$HOME/Library/Android/sdk ./gradlew testDebugUnitTest` | PASS，BUILD SUCCESSFUL in 49s |
| `ANDROID_HOME=$HOME/Library/Android/sdk ./gradlew :app:testDebugUnitTest --tests 'com.huanchengfly.tieba.post.database.*' --rerun-tasks` | PASS，AccountDao 2 条、HistoryDao 1 条，0 failures / 0 errors |
| 移动审计 | 19 个文件全部 `R100`；`git diff --find-renames -w` 增删行数为 0 |
| Room schema | `:core-data:kspDebugKotlin` 执行后 `core-data/schemas` 工作树零变更，41 JSON 内容无 diff |
| MVI grep | `app/src/main/java` 命中 `BaseViewModel.kt` 与 `MainActivityV2.kt` 两处，均只有 `SharingStarted.Eagerly`；无 `WhileSubscribed` |

### 待总控处理

无共享禁区变更，无需总控补刀。repository 仍按范围要求留在 `:app`，等待后续数据域任务处理。

## P8 settings 验证抽取（2026-12-05）

### 变换内容

1. `ui/page/settings/**` 11 个源文件、`ui/common/prefs/**` 偏好 DSL、`CustomThemeDialog`、settings 专用 arrays/drawable/layout/strings 物理迁入 `:feature-settings`；原 Kotlin package 保持不变，降低调用面漂移。
2. `@Destination` 声明随页面迁移。feature KSP 使用 `mode=destinations` + `moduleName=featureSettings`，只导出 `featureSettingsDestinations`；`:app` 新增 `AggregatedNavGraphs.root` 按 route 合并 app 生成 root 与 feature 目的地，`DestinationsNavHost` 只消费聚合图。
3. `:feature-settings` 通过 Hilt `SettingsBridgeEntryPoint` 消费 `SettingsBridge`/`SettingsBlockRepository`；`:app` 以 `AppSettingsBridge`/`AppSettingsBlockRepository` + `@Binds` 绑定既有实现。feature 不 import `:app`，AppUpdater 暂留 `:app`，About 只依赖枚举化 check 接口。
4. 主题页消费 bridge 的 theme state / switch / color resolver；自定义主题对话框改为外部传入初始色并由 bridge 展示，保持 UI 行为一致。BlockList 的失败 toast 改为 feature 事件在页面内等价展示，仍为短 toast。
5. 基座补齐：prefs DSL 按当前只有 settings 使用而随 settings；`Container/LazyLists/Tabs/States/Buttons/Errors/LeadingIcon/NavigatorProvider`、toast/goToActivity/battery/photo-picker、异常模型、CommonResponse/ErrorMsgAdapter、TranslationUtil、HttpConstant、AppPreferencesUtils、LauncherIcons、共享 strings/raw 等多域面迁入 core。ThemeUtil 仍留 `:app`，以 bridge 解耦。
6. settings-only resources 迁 feature；被 app manifest 继续使用的 launcher mipmap 采用 feature 本地副本参与 About 展示，manifest 资源仍由 `:app` 主导。`dialog_custom_theme` 布局的局部色/color state/drawable 补入 feature 以通过 library resource link。

### 决策理由

- 粒度按变更边界：settings 页面 + 偏好 DSL 是一个用户可独立变更域；被 main/user/settings 共用的 LeadingIcon、状态屏、导航 provider、平台 helper 下沉 core-ui，防止 feature lane 复制。
- 多模块导航不采用 feature 生成 NavGraph 抢占 root；feature 只导出目的地列表，`:app` 是唯一图聚合点，保住「壳聚合导航」边界。
- `AppPreferencesUtils` 下沉 `:core-data` 是为了让 feature 页面共享既有 DataStore 门面；其中 app 图标/主题默认值改为 `PreferenceDefaults` 常量，字面量零变更。
- `TranslationUtil` 下沉 `:core-network`，CommonResponse/异常/HTTP 常量下沉 `:core-api`，为 P7 域治理提前清除 core 依赖死角；Lane A 暂缓清单中的 `CommonResponse` 现已解决。
- feature 本地复制少量 dialog 布局默认色是为 library resource link 独立通过；值与 `:app` 完全一致，运行时合并仍可由 app 同名资源覆盖，不改变夜间/主题行为。

### 自验结果

| 门 | 结果 |
|---|---|
| `./gradlew assembleDebug` | PASS，BUILD SUCCESSFUL in 2m18s |
| `./gradlew assembleRelease` | PASS，BUILD SUCCESSFUL in 4m13s；R8 执行，`shrinkResources=false` |
| `./gradlew testDebugUnitTest` | PASS，BUILD SUCCESSFUL in 46s |
| 移动审计 | 先提交 55 条 `R100` 纯移动；第二个 commit 承载最小适配与边界新增 |
| 红线 grep | main 源码仅 `MainActivityV2` 与 `core-arch/BaseViewModel` 命中 `SharingStarted.Eagerly`，无 `WhileSubscribed` |
| schema/proto/version | 工作树与 HEAD diff 为空 |
| core 反向依赖 | core-*/build.gradle.kts、feature-*/build.gradle.kts 无 `project(":app")` |

提交：`b47aa2ec refactor(settings): pure move settings surfaces and shared primitives`、`97d6878b fix(settings): adapt feature boundaries and host bridges`。

## 当前状态（历史，已被文末最新状态覆盖）

**等待 lane 派发：lanes/ 已就绪，共 6 条。**
执行顺序：main → forum → user → search → misc → thread（thread 最后单独）。lane 分支建议：`feature/refactor-lane-m1/f1/u1/s1/x1/t-thread`。编排者创建 worktree 后把路径填入对应任务书即可派发；合并时总控按依赖序收口并统一更新 `:app` 聚合导航图。

## P8 前置轮第一轮 / P7 顺序二次修正（2026-12-05）

### 决策修正

forum lane 的阻塞证据证明：即使代码编译修复到 DTO 层，API-heavy domain 仍会被 `:app` Wire 生成物、`TiebaApi` 聚合接口和单域 repository 卡住。因此撤销“P7 后置到 P8 后”的旧决策；P8 必须等 API 层治理完成后再派发。

### 已完成前置

1. **proto 下沉**：189 个 `.proto` 从 `:app` 迁到 `:core-proto/src/main/protos`，`:core-proto` 启用 Wire 并保留生成包 `com.huanchengfly.tieba.post.api.models.protos.**`；`:app` 移除本地 Wire 生成配置。proto 文件 R100。
2. **DTO / smart-cast 收敛第一批**：`SearchThreadBean`、`ForumGuideBean` 迁 `:core-api`；`SearchThread`、`ForumGuide`、`ForumPage`、GeneralTabList、PbPage、Reply、User、Personalized/Hot 的跨模块 nullable 读取改为局部快照/requireNotNull，不改变 null 判断顺序或异常语义。
3. **utils 第二波**：helios/CUID 原语到 `:core-model`；`DateTimeUtils` 到 `:core-ui`；`HistoryUtil`、`FollowedForumsCache` 到 `:core-data`；Reply 专属 View 情绪渲染保留 `:app`，通用 `StringUtil` 下沉 core-ui。
4. **共享组件/路由契约**：`MyBackHandler`、`LazyLoad/LazyLoadHorizontalPager`、`LocalDestination` 下沉 core-ui；新增 `FeatureRoutes` route-builder 契约，配合既有 `RouteRuntime` 作为跨 feature 间接层。
5. **六域预接线**：main/forum/user/search/misc/thread 全部加上 core 依赖、Serialization/Parcelize/KSP、Compose Destinations feature mode、稳定 navigation 导出列表；`:app` api 依赖六模块并聚合到 `AggregatedNavGraphs.root`。空 destination list 保证接线可编译，lane 合并后填充。
6. **任务书重写**：六份任务书全部按真实 `@Destination` 修正，单域 repository 写入可写范围，明确 navigation 导出文件路径。

### 自验结果

| 门 | 结果 |
|---|---|
| `assembleDebug` | PASS |
| `assembleRelease` | PASS，R8 执行，`shrinkResources=false` |
| `testDebugUnitTest` | PASS |
| proto/schema/version | diff 为空 |
| core→app | core/feature build 无 `project(":app")` |

提交：`17b83e0f`、`719028aa`、`634348d0`、`b38aee09`、`5ef32fa4`、`3ba0ce0d`。

### 未完成阻断项（不得派发 API-heavy lane）

- `ITiebaApi` 124 方法和 `MixedTiebaApiImpl` 尚未按调用面拆成 domain contract/impl。
- Retrofit/interceptors/protocol request runtime 仍在 `:app/api`，未完成 `:core-network` 最终归属。
- Lane A 剩余 8 个白名单模型与 HotTopicBean 只读访问器未全部收敛。
- 因此当前 lanes/ 只是预接线后的重派草稿；在上述 A2/A3 完成并由总控复核前，不进入派发。

## API 收尾进度更新（历史，已被文末最新状态覆盖）

`:core-network` 已承接 ApiResult、CallAdapter、converter、multipart、interceptors 与 protocol exception；`:app` 通过 `NetworkRuntime` 注入 UA/连通性/cookie/MD5/文案，保持行为入口不变。Retrofit domain interfaces 与 `RetrofitTiebaApi` 暂留 `:core-api` 消费侧。`ITiebaApi` 124 方法域拆分、Mixed impl 拆分、Lane A 剩余 8 模型/HotTopicBean 访问器仍未完成。当前不可声明 lanes/ 可派发。


## API 域拆分收口（2026-12-05）

### 变换内容

1. **`ITiebaApi` 域拆分完成**：原 facade 现在只保留 15 个 domain contract 继承声明，直接方法数为 **0**。15 个 contract 分别是 ThreadStore、Message、Feed、Misc、Web、Search、AuthProfile、ForumInteraction、ForumPage、ForumProto、ThreadContent、PostPublish、UserAction、PbPage、UserProfile；`MixedTiebaApiImpl` 只做对应 `by` 委托聚合，Hilt `TiebaApi.getInstance()` 注入入口未改。
2. **本轮新增切片**：ForumPageApi（9 方法）、WebApi（13 方法）、ForumProtoApi（8 方法）、FeedApi（7 方法）、MiscApi（getForumList/mSign/sync）、UserActionApi（拉黑读写），投票两个方法归入既有 PostPublishApi；每个逻辑切片独立 commit，拆分前先做模型闭包下沉。
3. **共享模型/adapter 收敛**：本轮把 `ForumPageBean`、`SubFloorListBean`、`MediaAdapter`、`PicPageBean`、`ForumBean`、`StringToBooleanAdapter`、`VideoInfoAdapter`、`ZyqDefineAdapter`、`MessageListBean`、`MessageListAdapter`、`GetUserBlackInfoBean`、`PermissionListBean`、`ThreadStoreBean`、`SignResultBean` 全部 R100 迁入 `:core-api`。Lane A 报告的 8 个暂缓模型全部不再留在 `:app/api/models`。
4. **跨模块 smart-cast 消费面收敛**：`OKSignWorker`、`ForumViewModel`、`NotificationsListPage`、`ThreadStoreViewModel`、`BlockManager` 改为局部快照/等价安全调用；只处理编译器跨模块 public-API 限制，不改变 null 判断顺序、业务分支、文案或协议参数。
5. **HotTopic 只读访问器**：`TopicInfoRetBean` 与 `TopicInfoRetExtraBean` 补齐 Java getter，测试不再必须反射取 `extra` 等私有字段；字段与 JSON 序列化名不变。
6. **release 阻塞修复**：`:core-network` 与 `:app` 曾残留同包同名 `api/Utils.kt`，debug 编译不暴露、R8 报 `UtilsKt` 重复。删除 `:app` 旧副本，保留 `:core-network` 的 `NetworkRuntime` 版本；行为入口不变。
7. **ThreadStoreBean 注解收敛**：删除 `javax.annotation.concurrent.Immutable` 及 import。数据类与字段已是 immutable `val`，该 JSR-305 注解只带来额外 classpath 依赖；序列化与运行时行为不变。

### 决策理由

1. 接口切分按调用面/重载边界推进：先 ForumPage 最小域验证，再 Web（13 个 web/图片/举报方法一个重载族）、ForumProto（frs/thread/forum-detail/admin/history proto 族）、Feed/Home、Misc、UserAction；不在注释处盲切。
2. 投票发布方法归 `PostPublishApi` 而不是 MiscApi，因为它与发帖/回贴是同一发布动作域；sync、一键签到、论坛列表是低频横向入口，先归 `MiscApi`，后续 feature lane 若证明单一域消费可再收敛。
3. `FeedApi` 只保留个性化推荐、关注动态、热榜、话题榜；`getForumListFlow`/`mSign` 不混入 feed，避免通用层大杂烩。
4. 模型下沉优先保持同包路径，调用点 import 无需变化；只有跨模块 smart-cast 失效时才在消费侧建局部快照，不把协议 DTO 改成可变可见性 hack。
5. `:app` 旧 `Utils.kt` 删除而非反向依赖：网络工具最终归属 `:core-network`，App 层只通过 `NetworkRuntime` 提供平台信息，满足“无 core→app”。

### 自验结果

| 门 / 审计 | 结果 |
|---|---|
| `./gradlew assembleDebug` | PASS |
| `./gradlew assembleRelease` | PASS；R8 执行；convention plugin 锁定 `isMinifyEnabled=true`、`isShrinkResources=false` |
| `./gradlew testDebugUnitTest` | PASS（含 T2 API 映射测试与 HotTopic getter 断言路径） |
| `grep -cE '^[[:space:]]*fun ' ITiebaApi.kt` | 0 |
| MVI grep | 无 `stateIn(...WhileSubscribed...)` 命中；既有 Eagerly 用法保留 |
| proto / Room schema / version.properties | 工作树与 HEAD diff 为空 |
| core→app | core/feature 构建脚本无 `project(":app")` |
| Lane A 白名单复核 | `CommonResponse`、`MessageListBean`、`PicPageBean`、`web/ForumBean`、`GetUserBlackInfoBean`、`SubFloorListBean`、`ThreadStoreBean`、`SignResultBean` 均只存在于 `core-api/src/main` |

### 本轮提交

`295c9588`、`0d2d156b`、`92d6fcd6`、`9db6c38e`、`09b55345`、`11ab21dd`、`8a9ea996`、`26e914a4`、`be0d5542`、`e2030c51`、`e006375d`、`07ce505a`。

## 当前状态（最新）

**lanes/ 可派发：6 条 P8 feature lane 已就绪。**
执行顺序：main → forum → user → search → misc → thread（thread 最后单独）；分支建议仍为 `feature/refactor-lane-m1/f1/u1/s1/x1/t-thread`。P7/API 治理、proto/network 收敛、Lane A 模型收敛与 HotTopicBean 访问器全部完成，API-heavy feature lane 的前置阻塞已解除。编排者可创建 worktree 后填入任务书路径并派发；合并后由总控收口 `AggregatedNavGraphs` 与六域导航导出。

## P8 基座 v2 收口（2026-12-05）

### 变换内容
1. 共享 Compose 物理下沉：NetworkImage、Card/FeedCard、LoadMore、PullToRefresh、UserHeader、Chip、Block、Grid、Lists、EmoticonText、ListMenuItem、VerticalGrid、SearchBox/SearchThreadList 及 rich-text/video closure；原 app 实现已移除。
2. 共享模型与偏好组件：PhotoViewData/PicItem、PbContentRender、PhotoView helper、Prefs DSL/widgets（含 TextPref）进入 core-ui。
3. API 接线：15 个 domain contract、`ApiResult`、错误扩展、`NetworkRuntime`、`TiebaApi` core facade 进入 core-api；app 保留 Hilt `TiebaApiModule` 绑定 `MixedTiebaApiImpl` 并同步 `TiebaApi.bind`，Hilt 注入语义不变。
4. 宿主 runtime：HostDisplayRuntime、ImageRuntime、CoreIoRuntime、PhotoPathRuntime、ProtoTextRuntime、HostActionRuntime、LocalNotification/DevicePosture 契约进入 core；MainActivity/App 负责绑定。
5. Utils 终裁：BlockManager 进 core-data，配合 ProtoTextRuntime；copy/share/sign/report 是宿主能力，经 `HostActionRuntime` 暴露；PermissionUtils/ThemeUtil/FileUtil/ImageUtil 保持宿主实现，仅通过 runtime bridge 暴露能力，避免 core 反向依赖。
6. 资源策略：六域专属 strings/drawable/raw/layout 已按源码引用预复制到 feature res；lane 迁页时切各自 `R` 并删除 app 重复项，避免与进行中 lane 合并冲突。
7. 路由契约：FeatureRoutes 补 thread/subPosts/reply 与复杂 primitive overload；修正 web fallback；RouteRuntime 保留 ThreadInfo 快照参数，宿主直接绑定 ThreadPageDestination，不降级重载。
8. 导航聚合：root start route 迁移前回落 app start，迁移后固定匹配 FeatureRoutes.MAIN 的 featureMain 目的地。
9. 六个 feature 模块补齐 Compose/Material/icons、Lottie、ConstraintLayout、SystemUIBarsTweaker、Sketch 等构建依赖。

### lane 分支处置
`feature/refactor-lane-m1`、`feature/refactor-lane-u1` 已 rebase 到新主线；search/forum 无提交，重派时重建。

### 自验
`assembleDebug`、`assembleRelease`、`testDebugUnitTest` 见下方最终三道门记录；本段变更已通过多次 clean compile 后执行最终门。

### 最终三道门（2026-12-05）

| 门 | 结果 |
|---|---|
| `./gradlew assembleDebug` | PASS |
| `./gradlew assembleRelease` | PASS，R8 执行，release `isMinifyEnabled=true` / `isShrinkResources=false` |
| `./gradlew testDebugUnitTest` | PASS |
| MVI grep | 无 `stateIn(...WhileSubscribed...)` |
| proto/schema/version | 本轮无 diff |
| core→app | core/feature 构建无 `project(":app")` |

### 当前状态（最新）
**P8 v2 四条 lane 可重派。**
- `main`：继续 `feature/refactor-lane-m1`（已 rebase）。
- `user`：继续 `feature/refactor-lane-u1`（已 rebase）。
- `forum`：全新 `feature/refactor-lane-f1`。
- `search`：全新 `feature/refactor-lane-s1`。
- `misc`/`thread` 按任务书后置派发；thread 仍最后单独。

## P8 main lane 适配（2026-12-05）

### 变换内容

1. 继承 `89eb817a` 的 19 个 `R100` 纯移动成果，不重做移动；本次只做 feature 边界适配。
2. `:feature-main` 填充 `MainPageDestination`、`NotificationsPageDestination`、`HotPageDestination` 三项导出；`AggregatedNavGraphs` 运行时 start 继续固定匹配 `FeatureRoutes.MAIN`。
3. main 源码全部切换 `FeatureMainR`；54 个本域 strings 与 10 个本域 drawable 从 `:app` 删除，保留 feature 副本作为唯一本地资源。跨模块合并后 app 端继续按资源合并消费。
4. 宿主能力切换到共享契约：copy/sign 走 `HostActionRuntime`，通知流/折叠屏姿态走 `LocalNotificationCountFlow`/`LocalDevicePosture`，跨 feature thread/subposts/user/web 导航走 `RouteRuntime`，search/forum 路由走 `FeatureRoutes`。
5. main 专属局部模型建为 `feature.main.model.ThreadItemData/distinctById`，不占用 app 侧旧 FQCN；补充 Hilt、animation-graphics、datastore、preview 依赖。
6. 因 Compose Destinations 的 root start 校验必须在 `:app` KSP 模块内可见，新增 `ui/page/main/LaneMainStartSeed.kt` 空 destination 作为生成器锚点；`AggregatedNavGraphs` 仍以 feature MainPage 为真正运行时 start，未引入 feature→app 依赖。

### 决策理由

1. history/threadStore/appTheme/settings/about/followList/hotTopicList/topicDetail 的路由契约还未进入 `FeatureRoutes`；用 feature 内 `FallbackRoutes + Direction` 避免导入其他 feature 或 `:app` 生成目的地。待共享路由契约下沉后可一次性删除。
2. CUID 与主题日夜切换仍无共享 runtime 契约，临时建 `MainFeatureRuntime` 的 provider/switcher 缺口；feature 不复制 app 实现，也不反向依赖 `:app`。
3. `MainPage` 同时保留 `@RootNavGraph(start=true)` 与 `@Destination(start=true)`，`@RootNavGraph` 在 feature destinations-only 模式被忽略，后者仅支撑 app 生成器校验；真实 start 由聚合层决定。
## Lane F1 报告（2026-12-05）

### 动了什么

1. **纯移动（R100）**：`ui/page/forum/**` 共 12 个页面/ViewModel，以及 `FrsPageRepository.kt`、`GeneralTabListRepository.kt` 全部按原包路径迁入 `:feature-forum`。首个 commit 的 14 个移动均为 `R100`，`-w` diff 为 0 insertion / 0 deletion。
2. **路由导出**：四个精确目的地 `ForumPage`、`ForumDetailPage`、`ForumRuleDetailPage`、`ForumSearchPostPage` 生成 `featureForumDestinations` 并由 `FeatureForumDestinations.kt` 导出；`@Destination` 参数、deep link、route 与函数名未改。
3. **跨域导航接线**：forum 内部跳转只使用 forum 自身 generated destination；thread、subPosts、reply、userProfile 改为 `RouteRuntime.navigateThread/navigateSubPosts/navigateReply/navigateUserProfile` 与对应 request 快照。forum 源码不再 import 其他域 destination 或 `:app`。
4. **宿主能力解耦**：分享改 `HostActionRuntime.share`；repository/搜索历史 ViewModel 的 `App.INSTANCE` 改为 `HostDisplayRuntime.context()`。桌面快捷方式所需的 `requestPinShortcut` 以 forum 局部实现承载（原 `HostActionRuntime` 只有 copy/share/sign/report，无 pin-shortcut 契约）。
5. **最小构建适配**：补 `:feature-forum` 缺失的 Hilt annotation/KSP、DataStore、core、Sketch core、Compose tooling preview 依赖；新增 forum 局部 `ThreadItemData/distinctById` 以切断对仍留在 `:app/ui/models` 的共享模型引用。
6. **资源收口**：补 2 个快捷方式文案；删除 `:app` 中 28 个 forum 迁移后已无 app 消费点的 string。其余同名 string 因 search/user/thread/main 等 `:app` 页面仍消费，未删除。
7. **旧 app 聚合兼容**：在 `:feature-forum` 内为旧 `ui.page.destinations` 包路径提供 4 个 forum destination 只读兼容导出，避免本轮越权改 31 处 `:app` 消费点。forum 源码内部没有走该兼容包。

### 决策理由

1. `ThreadItemData` 同时被 main/forum 消费，但不在本 lane 可写范围，也无法移入 core；为满足“无 feature→app”，在 forum 域建立等价局部模型，行为保持 block 判断与 hidden 偏好一致。
2. repository 仍使用静态缓存和协议对象结构；仅把 application context 访问改到已绑定的 host runtime，不改变缓存 key、过滤条件、请求参数和返回流。
3. 跨域复杂参数（尤其是 `ThreadInfo` 预览）继续走 `RouteRuntime` request，避免 feature 间生成类型耦合；同域目的地允许 generated 类型，保证本轮只迁移 forum 且不扩大路由契约。
4. 兼容导出是本 lane 可写范围内的最小编译适配，让 `:app` 聚合层保持既有 import；这不是 forum feature 对其他 feature 的依赖。

### 自验结果

| 门 / 审计 | 结果 |
|---|---|
| `ANDROID_HOME=$HOME/Library/Android/sdk ./gradlew assembleDebug` | PASS，BUILD SUCCESSFUL in 1m30s |
| `ANDROID_HOME=$HOME/Library/Android/sdk ./gradlew assembleRelease` | PASS，BUILD SUCCESSFUL in 4m17s；R8 执行，shrinkResources 保持关闭 |
| `ANDROID_HOME=$HOME/Library/Android/sdk ./gradlew testDebugUnitTest` | PASS，BUILD SUCCESSFUL in 47s |
| feature→app import | 无命中 |
| MVI `WhileSubscribed` | 无命中 |
| proto / schema / version | 本轮无 diff |

### 待总控处理

1. 下沉 history/threadStore/appTheme/settings/about/followList/hotTopicList/topicDetail 到 `FeatureRoutes`，替换 `feature-main` 的 `FallbackRoutes`。
2. 为 CUID provider 与主题日夜切换增加共享宿主 runtime 并在 `App`/`MainActivityV2` 绑定；当前 `MainFeatureRuntime` 未绑定会在运行期显式失败。
3. 评估用一个正式的跨模块 root-start 契约替换 `LaneMainStartSeed`，或将 seed 收口重命名为宿主导航锚点。
| `ANDROID_HOME=$HOME/Library/Android/sdk ./gradlew assembleDebug` | PASS |
| `ANDROID_HOME=$HOME/Library/Android/sdk ./gradlew assembleRelease` | PASS，R8 执行；既有 Compose mapping tokenization warning |
| `ANDROID_HOME=$HOME/Library/Android/sdk ./gradlew testDebugUnitTest` | PASS，16 tests / 0 failures / 0 errors / 0 skipped |
| MVI grep | forum 无 `WhileSubscribed`；既有 `BaseViewModel` Eagerly 未改 |
| proto / Room schema / `version.properties` | 与移动前基线 diff 为空 |
| core/feature→app | 无 `project(":app")` |
| forum forbidden imports | 无 `App`、`utils.TiebaUtil`、`utils.requestPinShortcut`、`ui.page.destinations.*` import |
| R100 | 首个 commit `git show --find-renames`：14 files 全部 `R100` |

### 本轮提交

`5df7f14d`（forum sources 纯移动）、`3b33ac4f`（runtime/route/resource 最小适配）。

### 待总控裁决

1. **`ThreadItemData` 归属**：main/forum 双消费且已形成 forum 局部副本。建议后续下沉 core-ui/core-api 统一模型，或裁决 main lane 迁移时复用 forum 局部模型，避免长期重复。
2. **destination 兼容导出生命周期**：`:app` 31 处旧包路径 import 当前由 `ForumDestinationExports.kt` 承接。总控可在合并后批量切到 feature generated 包，或保留为 `:app` 聚合兼容 API。
3. **`HostActionRuntime` pin-shortcut 契约**：基座未提供 send-to-desktop 能力；本轮用 forum 局部实现保持行为。若 shortcut 会跨 user/main 域复用，应上提 runtime，并在 `:app` 绑定统一实现。
4. **同名 string 未清理**：预复制的 46 条中有部分与 search/user/thread/main 仍共用；本轮只删除无消费点条目。待各域迁移完成后由总控统一删除共享残留。
## Lane u1 报告（2026-12-05）

### 变换内容
1. `feature-user` 10 个迁移源完成契约适配：资源切 feature `R` 别名，ViewModel 上下文走 `HostDisplayRuntime.context()`，用户复制走 `HostActionRuntime.copy`，窗口尺寸走 core-ui `LocalWindowSizeClass`。
2. `UserProfilePage` / `FollowListPage` 两个目的地精确生成并填充导出列表；`UserPostPage` / `UserLikeForumPage` 的 forum/thread/subPosts/userProfile 跳转改为 `FeatureRoutes` + Compose Destinations `Direction` 包装。
3. `EditProfileActivity` 移除 `:app` 依赖：本模块内新增 `EditProfileHostRuntime` 承接 PhotoPicker、存储权限与系统栏外观契约；UCrop 保留在 feature 本地实现。
4. app 侧删除 51 个 user strings、2 个 user drawable、`lottie_hide` raw 与 `card_margin` 重复 dimen；feature 侧补充遗漏的 `profile_sex_unset` 与本页使用的 `card_margin`，共享 `button_cancel`、`toast_add_success`、`lottie_empty_box` 继续取 `CoreUiR`。
5. 因任务书可写范围不含其他 app 调用点，新增 `UserDestinationCompatibility` 旧包路径桥接，保证当前 `:app` 可编译；该文件已标记待总控删除。

### 待总控事项
- 把 app 中 `UserProfilePageDestination` / `FollowListPageDestination` 调用点切换到 `FeatureRoutes` / `RouteRuntime` 后删除 `UserDestinationCompatibility.kt`。
- 在宿主绑定 `EditProfileHostRuntime`：`isPhotoPickerPreferred`、`pickPortrait`、`requestStoragePermission`、`statusBarFontDark`、`navigationBarFontDark`。当前默认 no-op，不 import `:app`。
- 后续总控可决定把 `EditProfileHostRuntime` 上收为共享 Permission/Photo runtime。

### 自验门
| 门 / 审计 | 结果 |
|---|---|
| `assembleDebug` | PASS |
| `assembleRelease` | PASS，`:app:minifyReleaseWithR8` 执行 |
| `testDebugUnitTest` | PASS |
| MVI | 无 `stateIn(...WhileSubscribed...)` |
| proto / Room schema / version.properties | 无 diff |
| feature→app | feature-user 无 `project(":app")`、无 `App` / `BaseActivity` import |
| app user 资源重复 | 51 strings、2 drawables、1 raw、1 dimen 已删除，grep 复核为空 |

### 本轮提交
`9f753dce`（契约适配）、`3b6d6573`（资源去重与导航兼容桥）。
## Lane search 报告（2026-12-05）

### 动了什么

1. 将 `app/src/main/java/com/huanchengfly/tieba/post/ui/page/search/**` 的 8 个文件纯 `git mv` 到 `:feature-search` 同包路径；先提交纯移动，再提交最小适配。
2. `SearchPage` 保持唯一 `@Destination`，KSP 以 `featureSearch` 生成；`featureSearchDestinations` 从空列表切换为生成的 `SearchPageDestination`。`SearchForumPage`、`SearchThreadPage`、`SearchUserPage` 继续作为页面函数随迁，不单独生成目的地。
3. 跨域导航按契约收口：forum 使用 `FeatureRoutes.forum` + `Direction`；thread 使用 `RouteRuntime.navigateThread`；thread 作者与用户结果使用 `RouteRuntime.navigateUserProfile`。未 import forum/thread/user 生成 destination。
4. `SearchViewModel` 的 toast 文案从 `App.INSTANCE` 改为 `DataRuntime.requireContext().getString(...)`，源码消费 `FeatureSearchR`；`button_back` 复用 `CoreUiR`。本 lane 源码未发现复制/分享/举报/签到调用点，因此 `HostActionRuntime` 无需接线。
5. 基座漏配 Hilt ViewModel 与 Compose preview 依赖，`feature-search/build.gradle.kts` 最小补齐 `hilt.android`、`hilt.compiler`、`compose.ui.tooling.preview`。
6. 删除 app strings 中 11 个迁移后已无 `:app` 引用的搜索专属条目；其余 10 个同名 string 仍被 forum search-post、main/home、thread/history 等未迁域消费，按证据保留。
7. 因 `:app` main/home/notifications 三个未迁文件仍引用旧 `SearchPageDestination` 符号且超出 search lane 可写范围，`:feature-search` 暂导出同包 typealias 兼容。这只是类型桥，不复制 app 业务实现，也不形成 feature→app。

### Lane search 自验结果

| 门 / 审计 | 结果 |
|---|---|
| `ANDROID_HOME=$HOME/Library/Android/sdk ./gradlew assembleDebug` | PASS，BUILD SUCCESSFUL in 9s |
| `ANDROID_HOME=$HOME/Library/Android/sdk ./gradlew assembleRelease` | PASS，BUILD SUCCESSFUL in 4m15s；R8 执行；既有 Compose tokenization warning |
| `ANDROID_HOME=$HOME/Library/Android/sdk ./gradlew testDebugUnitTest` | PASS，16 tests / 0 failures / 0 errors / 0 skipped |
| 移动审计 | 8 个 search 文件全部 `R100`；纯移动 commit 内容 0 insertions / 0 deletions |
| MVI grep | feature/search 无 `SharingStarted.WhileSubscribed`；`BaseViewModel` 既有 `SharingStarted.Eagerly` 保留 |
| proto / Room schema / version.properties | 本轮 diff 为空 |
| core/feature→app | `feature-search` 与 core 构建脚本无 `project(":app")` |
| feature→feature | search 源码无 forum/thread/user 生成 destination import |

### 本轮代码提交

`36200a4e`（纯移动）、`cb2b4d3b`（最小适配与资源切换）。

### 待总控处理

1. main/home/notifications 三处 `SearchPageDestination` 旧调用点由总控在 main lane 或导航收口阶段切 `FeatureRoutes.SEARCH`，然后删除 search 的同包 typealias。
2. 10 个 app/feature 同名 string 与多个未迁域共享：`button_clear_all`、`button_expand_less_history`、`button_expand_more_history`、`hint_search`、`tip_empty`、`title_forum`、`title_search_history`、`toast_clear_failure`、`toast_clear_success`、`toast_delete_failure`；对应 lane 迁移后继续删除 app 副本。
3. `FeatureRoutes.SEARCH` 当前是字符串契约，feature 内 `SearchPage` 导出走生成 destination；总控可在多 lane 合并后统一决定是否补 route-only 导航 runtime，避免中间 typealias。

## P8 v3 第一波合并与收口（2026-12-05）

### 合并
按 main → forum → user → search 合并四条 lane；main/forum/user/search 合并资源冲突按“保留双方报告 + 保留剩余 app strings、去重同名项”解决；每条合并后跑 `:app:compileDebugKotlin`，全部 PASS。

### 收口
1. 删除 search/forum/user 三组 destination compatibility；app forum 旧包 import 切 feature generated 包；app user 调用点改 `RouteRuntime.navigateUserProfile`。
2. `FeatureRoutes` 补 appTheme/settings/about/followList/hotTopicList/topicDetail/threadStore；main `FallbackRoutes/Direction` 删除，main 内改共享 route contract；共享 `routeDirection` 下沉 core-ui。
3. `LaneMainStartSeed` 正式化为永久 `AppStartAnchor`，用 `@RootNavGraph(start=true)` 保留 :app KSP 根锚点；运行时 start 仍由聚合图选择 feature MainPage。
4. 绑定 `MainFeatureRuntime`（CUID/night mode/switch）、`EditProfileHostRuntime`（photo picker intent/storage/status/navigation bars）、`HostActionRuntime.pinShortcut`；forum 局部 shortcut 实现上提 core-ui，删除 forum 局部版。
5. `ThreadItemData/distinctById` 统一到 `core-ui/ui.models`，删除 main/forum/app 三份重复。
6. 新增 `tieba-android-feature` convention plugin，固化 feature 通用 serialization/parcelize/KSP destinations/Compose/icons/Lottie/ConstraintLayout/SystemUIBars/Sketch 依赖；六域 feature build 改用该 plugin。

### P8 v3 最终三道门

| 门 | 结果 |
|---|---|
| `./gradlew clean assembleDebug` | PASS |
| `./gradlew assembleRelease` | PASS，R8 执行，release `isMinifyEnabled=true` / `isShrinkResources=false` |
| `./gradlew testDebugUnitTest` | PASS |
| MVI grep | 无 `stateIn(...WhileSubscribed...)` |
| compatibility grep | 无 SearchDestinationCompatibility / ForumDestinationExports / UserDestinationCompatibility / FallbackRoutes / LaneMainStartSeed |
| proto/schema/version | 本轮无 diff |

## Lane thread 报告（2026-12-05）

### 动了什么

1. **纯移动（R100）**：`ThreadPage.kt`、`ThreadViewModel.kt`、`PbPageRepository.kt` 按原包路径迁入 `:feature-thread`；首个 commit 三个 rename 均为 `100%`，`-w` diff 为 0 insertion / 0 deletion。未拆巨型文件。
2. **目的地导出**：仅 `ThreadPage` 生成并导出 `featureThreadDestinations`；`threadId/forumId/postId/seeLz/sortType/from/extra/threadInfo/scrollToReply` 参数与 deep link 未改。同域 origin-thread 跳转和 `MyBackHandler.currentScreen` 使用 feature 内 generated `ThreadPageDestination`。
3. **路由与宿主边界**：subPosts/reply 改 `RouteRuntime.navigateSubPosts/navigateReply` request 快照；user/profile 沿用 `RouteRuntime.navigateUserProfile`；forum 改 `FeatureRoutes.forum(...).routeDirection()`。copy/share/report 改 `HostActionRuntime`；`App.INSTANCE` 改 `HostDisplayRuntime.context()`。thread 源码无 `:app` import、无 `project(":app")`。
4. **最小构建适配**：`feature-thread` 补 Hilt annotation/KSP 与 `:core-network`（`Boolean.booleanToString()` 所在层）；保留既有 feature 显式依赖，未重排全部 feature 构建脚本。
5. **反向依赖最小适配**：文件内补 private `removeAt`、`Post.subPosts`、level-color helper，切断对 app 侧扩展/工具的依赖；`ThreadItemData/distinctById` 未复制，thread 自身 MVI 模型仍保持原类型。
6. **资源收口**：feature 侧 52 个 string 全部消费 `FeatureThreadR`；`title_delete/toast_delete_success/title_empty/btn_refresh` 复用 `CoreUiR`，空态 raw 复用 `CoreUiR.raw.lottie_empty_box`。删除 `:app` 中 33 个迁移后已无 app 消费点的 thread 专属 string；另 19 个同名 string 因 SubPosts、TopicDetail、WebView、History、Reply 等未迁/宿主页仍消费，按证据保留。
7. **旧 app 聚合兼容**：因 `MainActivityV2`、`HistoryListPage`、`TopicDetailPage`、`SubPostsPage`、`ThreadStorePage`、`WebViewPage`、`utils.kt` 共 7 个越界文件仍 import 旧 `ui.page.destinations.ThreadPageDestination`，在 `:feature-thread` 增加只读 typealias 兼容；thread 源码内部不使用该兼容包。

### Lane thread 自验结果

| 门 / 审计 | 结果 |
|---|---|
| `ANDROID_HOME=$HOME/Library/Android/sdk ./gradlew assembleDebug` | PASS，BUILD SUCCESSFUL in 28s |
| `ANDROID_HOME=$HOME/Library/Android/sdk ./gradlew assembleRelease` | PASS，BUILD SUCCESSFUL in 2m 22s；R8 执行；既有 Compose tokenization warning |
| `ANDROID_HOME=$HOME/Library/Android/sdk ./gradlew testDebugUnitTest` | PASS，16 tests / 0 failures / 0 errors / 0 skipped |
| 移动审计 | 3 个移动文件全部 `R100`；纯移动 commit 内容 0 insertions / 0 deletions |
| MVI grep | feature/thread 无 `stateIn(...WhileSubscribed...)`；`BaseViewModel` 既有 `SharingStarted.Eagerly` 保留 |
| proto / Room schema / version.properties | 本轮 diff 为空 |
| core/feature→app | thread 源码无 `App` import；feature 构建无 `project(":app")` |
| feature→feature | thread 业务源码无其他 feature generated destination import |

### 本轮代码提交

`2544b224`（纯移动）、`5513202b`（最小适配、目的地导出与资源切换）。

### 待总控处理

1. 7 个 `:app` 旧 `ThreadPageDestination` 调用点由总控在导航收口阶段切 `RouteRuntime.navigateThread` 或 feature generated 包，然后删除 `ThreadDestinationCompatibility.kt`。
2. `HostActionRuntime` 当前公开字段名为 `reportPost`，thread 已走该 runtime；总控可补 `fun report(...)` 便捷方法并统一命名。
3. `HostActionRuntime.reportPost` 现有 host 绑定内部仍复用 `TiebaUtil.reportPost` 并直接导航 web；后续可将 URL 交给 `onUrl` 回调，避免 host 实现隐式导航。
4. 当前 feature 构建实际仍使用 `tieba-android-compose-library`，v3 说明中的 `tieba-android-feature` convention 未落到各 feature build；本轮未越权重构，仅最小补齐 thread 缺口，总控可统一切换。
5. 19 个 app/feature 同名 string 与未迁域共享，后续对应 lane/收口迁完后继续删除 app 副本。

## 当前状态（最新）
**P8 第二波：thread lane 完成，合并与总控收口待执行。**
两份任务书已按 v3 基座、HostActionRuntime、统一 ThreadItemData、feature convention plugin、资源清理策略更新；thread 保持最后单独执行。

## Lane misc 报告（2026-12-05）

### 变换内容

1. **纯移动（R100）**：19 个 misc 页面/ViewModel/Activity（含 `MonetTestPage`）按原包路径迁入 `:feature-misc`；后续发现迁移闭包后又以独立 R100 commit 迁入 WebView Compose wrapper、Reply 上传 repository、Reply 文本/IME/撤销输入闭包、`EmoticonSpanV2` 与 undo 菜单。两个移动 commit 分别为 19 个与 9 个 `R100`，`-w` 增删行为 0。
2. **路由导出**：11 个精确目的地 `CopyTextDialogPage`、`HistoryPage`、`TopicDetailPage`、`HotTopicListPage`、`LoginPage`、`ReplyPage`、`SubPostsPage`、`SubPostsSheetPage`、`ThreadStorePage`、`WebViewPage`、`MonetTestPage` 全部填充 `featureMiscDestinations`。
3. **跨域导航收口**：thread/subPosts/userProfile 统一 `RouteRuntime`，forum/基础 thread 路由统一 `FeatureRoutes + routeDirection`；SubPosts 复杂回帖继续 `ReplyArgs + ReplyDialog`。ThreadInfo 基础快照字段不丢参数。
4. **宿主动作解耦**：复制走 `HostActionRuntime.copy`，SubPosts/PostCard 举报走 `HostActionRuntime.reportPost`。本 lane 原 19 文件没有 share/sign 调用点，未接线。PhotoView 图片下载、Reply 图片上传、WebView 系统权限/权限提示/文件选择分别拆入 `MiscHostRuntime`、`MiscReplyRuntime`、`MiscWebViewRuntime`，全部不 import `:app`。
5. **PhotoViewActivity** 从 app `BaseComposeActivityWithParcelable` 解耦为 `@AndroidEntryPoint ComponentActivity`，feature 内重建 Compose 宿主、主题、系统栏与窗口尺寸 provider；manifest 注册不改。
6. **资源收口**：misc 源码全部切 `FeatureMiscR`；删除 app 无引用的 62 条 misc strings（60 条预复制收口 + undo/redo）、3 个 drawable、`layout_reply_edit_text`；追加 menu 所需 undo/redo 与 SubPost 主楼层渲染所需 7 条 string 到 feature。仍被 app thread/permission/sign 域消费的同名 string 按证据保留。
7. **构建依赖**：补 Hilt/VM、Kotlin Reflect、ZoomImage、Browser、Lifecycle/Activity；KSP `featureMisc` 导出保持 destinations-only。

### R8 生成 facade 收口

`MonetTestPage` 和 app 根锚点使 `:app` 与 `:feature-misc` 都在同一 `ui.page` 根生成 `Destination.kt`/`NavArgsGetters.kt`，Kotlin facade 同为 `DestinationKt`/`NavArgsGettersKt`，release R8 报 duplicate class。直接改 `compose-destinations.codeGenPackageName` 会迫使 5 个超出本 lane 可写范围的 `:app` 聚合文件切 import。因此 feature-misc 构建增加 variant 内 rename task：只把生成文件名改为 `FeatureMiscDestination.kt`/`FeatureMiscNavArgsGetters.kt`，生成包、目的地类型、route 字符串与 `:app` 旧 import 全部不变；Kotlin facade 变为 `FeatureMiscDestinationKt`/`FeatureMiscNavArgsGettersKt`，未新建兼容桥。release 需带 `--no-build-cache` 验证，避免 build cache 还原旧 facade。

### Lane misc 自验结果

| 门 / 审计 | 结果 |
|---|---|
| `ANDROID_HOME=$HOME/Library/Android/sdk ./gradlew assembleDebug --no-build-cache` | PASS，BUILD SUCCESSFUL in 28s |
| `ANDROID_HOME=$HOME/Library/Android/sdk ./gradlew :feature-misc:clean assembleRelease --no-build-cache` | PASS，BUILD SUCCESSFUL in 1m51s；R8 执行，release minify=true / shrinkResources=false |
| `ANDROID_HOME=$HOME/Library/Android/sdk ./gradlew testDebugUnitTest` | PASS，16 tests / 0 failures / 0 errors / 0 skipped |
| 移动审计 | 19 + 9 个移动文件全部 `R100`；两个纯移动 commit `-w` 均 0 insertion / 0 deletion |
| destination 数 | 11 个 `@Destination`，导出列表非空 |
| MVI grep | feature-misc 无 `SharingStarted.WhileSubscribed` |
| proto / Room schema / version.properties | 本轮无 diff |

## 登录 300000 根因修复：恢复 loginBean 身份链（2026-12-05）

### 根因（上游分叉点实锤）

对比分叉点 `54681afc` 的原版 `AccountUtil.fetchAccountFlow` 后确认：重构后的 `AccountAuthGatewayBridge.fetchAccount` 是登录 300000 的根因，不是服务端风控必然失败。

1. **网关桥接丢 uid**：桥接签名只有 `bduss/sToken/cookie`，于是构造 `uid="0"` 的 Account 并调用 `getUserInfoFlow(0L, ...)`。百度查不到用户 0，返回 300000「未知错误」。
2. **上游容错丢失**：原版 `getUserInfoFlow(account.uid.toLong(), ...).map { checkNotNull(it.data_?.user) }.catch { emit(account) }` 允许资料补全失败（包括 300000）后用 loginBean 身份完成登录；缺陷版网关把 `checkNotNull + check(uid > 0) + check(name 非空)` 放在必经路径，资料接口异常被提升为登录失败。
3. **tbs 身份源丢失**：原版身份来自 `loginBean.user.id/name/portrait` 与 `loginBean.anti.tbs`，资料接口只补 `nameShow/portrait`。缺陷版网关另行造 Account，返回结果没有稳定携带 loginBean 的 tbs。

此前 D4 的“失败显式暴露、空壳身份禁止入库”方向保留，但校验收敛到 loginBean 建档阶段；资料补全层恢复上游 catch 容错。

### 修复

提交 `f2b0532d fix: restore login identity flow`：

1. `AccountAuthGateway.fetchAccount(bduss, sToken, cookie): Flow<Account>` 改为 `fetchUserInfo(uid, bduss, sToken): Flow<ProtoUser>`。网关只按真实 uid 拉 proto user，缺失 user 时 `checkNotNull` 抛错，不再造半空 Account。
2. `AccountAuthGatewayBridge` 使用调用方传入的真实 uid 调 `getUserInfoFlow`，入口 `require(uid > 0)`；删除原桥接层的 `uid=0` Account、`check(name)` 与吞错语义。
3. `AccountUtil.fetchAccountFlow` 恢复原版链路：`loginFlow → zip initNickNameFlow → 用 loginBean 建/更新 base（uid/name/tbs/portrait）→ zip fetchZid → flatMapConcat fetchUserInfo 补 nameShow/portrait → catch { emit(base + zid) } → onEach 入库 + 刷新 allAccounts`。
4. D4 校验保留在 base 建档后：`uid > 0 && name 非空 && tbs 非空`，否则抛 `TiebaLocalException`，不进入资料补全、不入库。
5. 资料补全失败记录 `AccountUtil failed to supplement account uid=...` 后以上游语义回落到 loginBean 身份。
6. grep 全仓确认旧 `AccountAuthGateway.fetchAccount` 消费点已清零；唯一网关实现为 `AccountAuthGatewayBridge`。

### 单测

新增 `AccountLoginFlowTest`：

1. `userInfoFailureCompletesLoginWithLoginIdentity`：资料接口抛 300000 时，flow 仍以 loginBean 的 uid/name/portrait/tbs 完成，携带 zid 并入库。
2. `emptyLoginUserThrowsBeforeUserInfoRequest`：loginBean 是 uid=0/name 空的空壳时抛 `TiebaLocalException`，且不发起 `fetchUserInfo`、不触发入库。

提交：`f2b0532d fix: restore login identity flow`。

## D10/D11 静默失败诊断（2026-12-05）

### 现象

搜索入口和通知页进入即渲染 `ErrorScreen`（重新加载复现），logcat 无异常。两个 producer 原来都把异常转成 Failure partial，且没有任何日志，因此 UI 露出错误态而日志静默。

### 日志补齐

1. D10 主提交 `15c47240 fix(log): expose search init failures`：`SearchViewModel.Init` 的 `DatabaseUtil.getAllSearchHistories()` 失败现在记录 `search init failed` 与完整堆栈。
2. D10 追加提交 `40b57534 fix(log): expose search tab failures`：搜索可见错误占位实际由 forum/thread/user 三个子 tab 的 `StateScreen` 承载；因此同时补齐 `SearchForumViewModel`、`SearchThreadViewModel`、`SearchUserViewModel` 的 refresh/load-more 失败 `Log.e`。这些日志带 keyword/sortType/page 上下文。
3. D11 提交 `32ee5ca3 fix(log): expose notification failures`：`NotificationsListPartialChangeProducer` 的 Refresh 与 LoadMore 失败现在分别记录 type/page 与完整堆栈。

### 静态对照

- 与分叉点 `54681afc` 对比，`SearchViewModel.Init` 和通知 Refresh/LoadMore 的 catch 结构本身没有重构回归；静默日志是共同遗漏。
- 正常页与故障页没有共享单一断裂点：`SearchViewModel.Init` 只依赖 Room 搜索历史；通知依赖 `NEW_TIEBA_API.replyMeFlow/atMeFlow`；搜索三个子 tab 分别依赖 hybrid/official JSON search API。它们的共同模式是“catch 转 Failure 但不日志”，不能在无真实异常前归因到同一数据源。
- 当前 UI 承载审计：Search 的全局错误占位来自子 tab `StateScreen.isError`；`NotificationsListPage` 当前没有显式 `StateScreen/ErrorScreen`。若通知仍复现错误占位，真机日志除通知 producer 外还需要同时抓 D10/D11 的 tag 与 route/composition 树，以排除错误占位来自其他宿主组件。

后续等待用户重进页面抓取：`SearchViewModel`、`SearchForumViewModel`、`SearchThreadViewModel`、`SearchUserViewModel`、`NotificationsListViewModel`。

## 登录诊断日志扩展与关键路径审计（2026-12-05）

### 诊断基线

前序 `764365e3 chore: log login api rejection bodies` 已补两处关键诊断：

1. `FailureResponseInterceptor` 在抛 `TiebaApiException` 前记录 `api error url=... code=... body=<1KB>`。
2. `LoginPage` 的 `fetchAccountFlow.catch` 用 `Log.e("LoginPage", "login failed", it)` 输出完整异常与 cause 链。

### 本轮新增日志 / 兜底

提交 `b30616da fix(log): surface critical error paths`：

| 位置 | 变换 | 目的 |
|---|---|---|
| `ConnectivityInterceptor` | timeout/socket/SSL 且 App 认为在线的包装分支补 `Log.w`，两个包装分支均保留原始 cause | 防止“在线但校验态抖动”场景再次只剩无因 `NoConnectivityException` |
| `FailureResponseInterceptor` | API 错误响应 JSON 解析失败记录 `Log.w` | 区分“响应体可解析但服务端拒绝”与“错误响应体解析失败” |
| `ProtoFailureResponseInterceptor` | proto CommonResponse decode 失败记录 `Log.w`，仍按原行为透传响应 | 保留防卡死兜底，但不再静默 |
| `AccountUtil.init` | 当前账号恢复失败记录 `Log.w` | 消除启动期数据库/Preferences 异常静默 |
| `AccountUtil.newAccount` | 数据库保存失败记录 `Log.e` 并回调 `-1` | 恢复 LoginPage 已有的数据库失败 UI 分支，同时避免协程静默死亡 |
| `AccountUtil.switchAccount` | 账号读取失败记录账号 id 与 `Log.w` | 账号切换失败不再只剩 false |
| `WebView.onReceivedError` | 记录 url、error code 与 description | 登录 WebView 页加载失败可从 logcat 归因 |
| `ClientUtils.sync` | `printStackTrace` 升级为 `Log.w` | 登录参数依赖的 clientId/sampleId 同步失败保留可检索日志 |

### 审计结论

| 路径 | 结论 |
|---|---|
| 全部 Retrofit 拦截器 | 除上述三个 response/error 包装点外，`DropInterceptor`、`ForceLoginInterceptor`、`CommonParamInterceptor`、`StParamInterceptor`、cookie/header/sign 拦截器均无 catch 吞点 |
| `AccountAuthGatewayBridge.loginFlow / initNickNameFlow / fetchAccount` | 无吞错；异常穿透到 `LoginPage` catch |
| `AccountUtil.fetchAccountFlow / exit` | 无 catch 吞点；fetch 失败穿透到 LoginPage，exit 维持原直抛路径 |
| `GlobalEvent / AccountSwitched` | 无 catch 吞点 |
| `LoginPage / WebView.onPageFinished` | LoginPage 失败已有完整日志；onPageFinished 无异常分支，不需要包装 |
| 全仓 catch/runCatching 清点 | 共 139 处；本轮只改登录/账号/网络/WebView 关键路径，未把非登录媒体、缓存、主题、历史等 UI 路径纳入行为变换 |
| 首启参数时序 | `CuidUtils` 与 `UIDUtil.finalCUID` 同步生成；`ClientUtils.clientId/sampleId/baiduId/activeTimestamp` 在 App init 后异步加载并同步。登录页人工输入验证码的耗时通常晚于该链路，暂不改成同步阻塞；若新日志显示请求时字段缺失，再按证据修时序 |

### D8：验证码输入框首字符被吞

用户实测百度短信验证码输入框第一个数字丢失。已核对 `feature-misc` WebView 包装、`LoginPage` 和 `ImeInsetsConnection`：

1. 包装层没有 `setOnKeyListener`、`dispatchKeyEvent`、Compose key event 拦截、手动 requestFocus/clearFocus；LoginPage 也未使用 `imeNestedScroll`。
2. 已 fetch 上游 `HuanCheng65/TiebaLite` 当前 `4.0-dev`（`9295d1b5`）对照：`ui/widgets/compose/WebView.kt` 与本仓除本轮新增 `onReceivedError` 日志外内容一致；LoginPage 的 `WebView(...).onCreated` settings 与上游逐行相同。

结论：**不是 P8/misc 迁移回归**，定性为上游/Compose `AndroidView` + WebView/ROM IME 层已知问题，本轮不做焦点猜测性修复，任务书和冒烟清单应标注“上游已知问题”。若后续真机日志确认焦点时序，再单独做最小回归实验。
| core/feature→app | feature-misc 无 `project(":app")`；无 `App`/`BaseActivity`/app-only utils import |
| feature→feature | 无其他 feature 源码/generated destination import |
| typealias / compatibility grep | 无新建 typealias、Compatibility、DestinationExports |

### 本轮代码提交

`ac99d2e3`（19 个 misc 源纯移动）、`23e78c93`（9 个 misc 闭包纯移动）、`c58b1927`（runtime/route/resource 最小适配）、`1ac9268c`（R8 generated facade 隔离）。

### 待总控处理

1. **绑定三个 feature runtime**：`MiscHostRuntime.downloadImage/statusBarFontDark/navigationBarFontDark`、`MiscReplyRuntime.uploadImages`、`MiscWebViewRuntime.askPermission/showPermissionDialog` 当前默认安全 no-op 或显式失败，App 侧需接 `ImageUtil.download`、`ImageUploader.uploadImages`、`PermissionUtils.askPermission`、`PermissionDialog + SharedPreferences`。
2. **ThreadStore store extra 路由契约缺口**：旧调用携带 `ThreadPageFromStoreExtra(maxPid, maxFloor)`，但该类型仍属未迁移 thread 域；本 lane 已保留 threadId/postId/seeLz/sortType/from，未伪造 cast，也未丢 ThreadInfo 快照。总控需在 `RouteRuntime`/共享 thread 契约中补 store-extra，随后恢复 maxPid/maxFloor 提示参数。
3. **MiscPostCard 局部渲染闭包**：SubPosts 依赖 thread 域 `PostCard/PostAgreeBtn/UserNameText`，而 thread lane 尚未派发。为避免 feature→feature/app 反向依赖，misc 内暂建局部渲染实现并切 HostActionRuntime。thread lane 抽取 ThreadPage 时应上收或去重该闭包。
4. **Compose Destinations 生成 facade**：其他多包 feature 后续若与 app 同根生成 generic `Destination.kt`/`NavArgsGetters.kt`，可在总控收口统一采用 convention 内 rename 或 `codeGenPackageName + :app` import 批量切换。
5. **`FeatureRoutes.thread` store-extra**：如采纳共享 `ThreadStoreRouteExtra`，应连同 app `ThreadPageExtra` 类型归属一起裁决，避免跨模块 `Any?` cast 膨胀。

## P9 派发准备（2026-12-05）

### 变换内容

1. `60f9fa54` 完成 WIP 合流：删除 `MiscPostCard`，SubPosts 与 Thread 统一消费 `core-ui.ThreadPostCard`，`SubPostItemData` 收敛到 `core-ui.ui.models`；同时删除 app 侧无人消费的 `Post.subPosts` 扩展。
2. `462f3cc5` 修正总控台账：P8 六域完成、App 初始化已抽取、前任上下文爆仓与本次接续记录入库。
3. `516cc7d2` 提交六份 P9 任务书；`APP-INITIALIZER` 改写为总控亲自执行的剩余工作，不按已完成任务派发。
4. `ThreadPage.kt` 当前 2181 行、`ThreadViewModel.kt` 1325 行、`FeedCard.kt` 1109 行、`ForumPage.kt` 1231 行、`UserProfilePage.kt` 1194 行；`App.kt` 937 行、`AppInitializers.kt` 142 行。

### P9 可写范围与并行组

| Lane / task | 模块归属 | 执行约束 |
|---|---|---|
| `FEEDCARD` | `core-ui` | 可并行 |
| `FORUM-PAGE` | `feature-forum` | 可并行 |
| `USER-PROFILE-PAGE` | `feature-user` | 可并行 |
| `THREAD-PAGE` + `THREAD-VIEWMODEL` | `feature-thread` | 同域必须合并同 lane 或串行；禁止两个 worktree 同时动该域 |
| `APP-INITIALIZER` | `:app` | 总控亲自执行；代码边界独立，可与上述 lane 并行，但台账由总控收口 |

### 自验结果

| 门 / 审计 | 结果 |
|---|---|
| `assembleDebug` | PASS（WIP 后独立跑 25s；P9 文档提交后综合跑 UP-TO-DATE） |
| `assembleRelease` | PASS（WIP 后独立跑 2m2s，R8 执行；P9 文档提交后综合跑 UP-TO-DATE） |
| `testDebugUnitTest` | PASS（WIP 后独立跑 11s；P9 文档提交后综合跑 UP-TO-DATE） |
| MVI grep | 无 `stateIn(...WhileSubscribed...)` |
| proto / Room schema / version.properties | 本轮无 diff |
| feature/core→app | 无 `project(":app")` |

### 当前状态（最新）

**P9 可派发。** 编排者可创建 worktree / 分支；`THREAD-PAGE` 与 `THREAD-VIEWMODEL` 按同一域协调，其余 lane 可并行。总控现在暂停，等待派发指令。

## P9 App 初始化收敛报告（2026-12-05）

### 变换内容

1. `63e61988`：`Config` / `ScreenInfo` 抽为 `initializer/AppRuntimeState.kt` 的 `AppConfig` / `AppScreenInfo`；app 内引用点同步收敛。
2. `60754598`：`ThemeDelegate` 抽为 `initializer/AppThemeDelegate.kt`；`AppSettingsBridge` 改引顶层 delegate，嵌套私有 `packageName` / `isInitialized` 改为显式 `App.INSTANCE.packageName` / `App.isInitialized`。
3. `ff5572d1`：`bindAppRuntime` 拆成 `CoreRuntimeBindings` 与 `FeatureRuntimeBindings`，聚合入口保留在 `AppInitializers.kt`；拆分前后 runtime 赋值语句逐行 diff 为空。
4. `5de030a8`：崩溃导出、BlockManager、EmoticonManager 后台尾巴抽为 `AppBackgroundInitializer`；`thread` + `runBlocking` + 异常吞没语义不变。
5. `da351dee`：前台 Activity 注册表抽为 `AppActivityRegistry`；`App.addActivity/removeActivity/removeAllActivity` 公共入口保留并委托。

### 结果

- `App.kt`：937 行 → 314 行（目标 ≤700）。
- `AppInitializers.kt`：142 行 → 11 行启动绑定入口。
- 新增 initializer 分层：runtime state、theme delegate、core bindings、feature bindings、background、activity registry。

### 门 / 审计

| 门 / 审计 | 结果 |
|---|---|
| `clean assembleDebug` | PASS（同一 5m21s 综合门内） |
| `assembleRelease` | PASS，R8 执行，`isShrinkResources=false` |
| `testDebugUnitTest` | PASS |
| 启动顺序 | `App.onCreate` 调用顺序保持；后台线程/阻塞/异常语义保持 |
| runtime 赋值 diff | 拆分前逐行比对一致 |
| MVI grep | 无 `stateIn(...WhileSubscribed...)` |
| proto / Room schema / version.properties | 本轮无 diff |
| core/feature→app | 无 `project(":app")` |

### 边界说明

静态序列与语义等价已核验；本轮未做设备冷启动耗时基准。若编排者需要，可在 lane 合并后补真机冷启动冒烟。

### 当前状态

**P9 APP-INITIALIZER 主体完成，等待编排者合并四条 lane 后进入 FEEDCARD → FORUM-PAGE → USER-PROFILE → THREAD 收口。**
## Lane FEEDCARD 报告（2026-12-05）

### 变换内容

1. `FeedCard.kt` 从 1109 行降至 249 行；原公开 Composable 名称、参数、默认值与 `@JvmName` 全部保留在原包 facade，调用方零修改。实现下沉到 `ui/widgets/compose/feed/**` 的 internal 组件。
2. 拆解后文件均在 200~300 行粒度：`FeedUserHeader` 112、`FeedScaffold` 190、`FeedMedia` 273、`FeedPlaceholder` 91、`FeedOriginThread` 73、`FeedActions` 142、`FeedCardVariants` 261、`FeedVideo` 88、`FeedActionNumbers` 16。`FeedCard.kt` 只保留 facade 与少量 import。
3. 新增纯映射 `feedActionButtonCount`，统一 reply/agree/share 三处 “0/空→本地化空标签、数字→短数、非数字→原文” 规则；该规则从三个重复分支中上收，不改变文案或判断顺序。
4. Compose 稳定性检查：media 参数继续 `ImmutableList<ImmutableHolder<Media>>`；卡片/头/内容/动作 lambda 保持既有类型并原样下沉；未改 remember key、状态读取顺序、点击/预览/视频全屏分支。
5. 首次全量 debug 门曾暴露 `FeedCardPlaceholder` facade 在卡片变体抽取时被误删，已恢复并复跑；纯映射复核发现非数字计数若返回 null 会错误落到空文案，已改为原文回退。两次均为编译边界/行为审计闭环，未隐瞒。

### 拆解映射

| 旧 `FeedCard.kt` 代码段 | 新归属 |
|---|---|
| `ImmutableHolder<Media>.url`（旧 105–115） | `feed/FeedMedia.kt` |
| 私有/公开 `UserHeader`（旧 117–207） | `feed/FeedUserHeader.kt` + 原 facade |
| `Card`（旧 210–240） | `feed/FeedScaffold.kt` → `FeedCardContainer` |
| `Badge`（旧 242–267） | `feed/FeedScaffold.kt` → `FeedBadge` |
| `ThreadContent`（旧 269–319） | `feed/FeedScaffold.kt` → `FeedThreadContent` |
| `FeedCardPlaceholder`（旧 321–366） | `feed/FeedPlaceholder.kt` → `FeedCardPlaceholderSkeleton` |
| `ForumInfoChip`（旧 368–403） | `feed/FeedScaffold.kt` → `FeedForumInfoChip` |
| `MediaPlaceholder`（旧 405–435） | `feed/FeedMedia.kt` → `FeedMediaPlaceholder` |
| 两个 `ThreadMedia`（旧 437–609） | `feed/FeedMedia.kt` → 两个 `FeedThreadMedia` |
| `OriginThreadCard`（旧 611–634） | `feed/FeedOriginThread.kt` → `FeedOriginThreadCard` |
| 两个 `ThreadForumInfo`（旧 636–666） | `feed/FeedOriginThread.kt` → 两个 `FeedThreadForumInfo` |
| 三个互动按钮 + `ActionBtn`（旧 668–749、1015–1042） | `feed/FeedActions.kt` |
| 三个 `FeedCard` 变体（旧 751–989） | `feed/FeedCardVariants.kt` |
| `ActionBtnPlaceholder`（旧 991–1013） | `feed/FeedPlaceholder.kt` |
| `VideoPlayer`（旧 1044–1109） | `feed/FeedVideo.kt` → `FeedVideoPlayer` |
| 三处互动计数重复分支 | `feed/FeedActionNumbers.kt` → `feedActionButtonCount` |

### 本轮代码提交

`5a9d2872`（用户头）、`35b363ce`（卡片骨架/文本/吧信息）、`ac92692a`（媒体区）、`0e0964fe`（骨架屏）、`8a504b75`（互动按钮）、`5bdd8744`（转帖预览）、`ef003a81`（三种 FeedCard 变体）、`7db165a4`（视频播放器）、`95701ff5`（facade import 清理）、`1bd3988e`（计数映射 + 骨架 facade 恢复）、`ee299230`（非数字计数回退修复）。
## Lane P9 UserProfilePage 报告（2026-12-05）

### 变换内容

本 lane 只做 `UserProfilePage.kt` 结构拆解，不改页面行为、路由契约、登录态判断、关注/拉黑交互、文案与协议参数。`UserProfilePage` 源文件从 1194 行降到 277 行；新增 6 个拆分文件均落在 89~304 行。`UserProfilePage` 的 `@Destination` 函数签名保持 `uid: Long`、`DestinationsNavigator`、`pageViewModel()` 默认值不变；`FollowListPage` 与 generated destination 生成契约未触碰。

### 拆解映射

| 原符号 / 职责 | 现文件 | 当前行数 |
|---|---|---:|
| `UserProfilePage` 页面骨架 + `UserProfileContent` 宽窄屏分发 | `UserProfilePage.kt` | 277 |
| `PreviewPermissionDialog` + `PermissionSettingDialogM2` 拉黑权限弹窗 | `UserProfileDialogs.kt` | 151 |
| `UserProfileDetail` 资料头/关注编辑入口 + `HorizontalDivider` | `UserProfileDetail.kt` | 304 |
| `UserProfileContentNormal` 窄屏 Tab 内容 | `UserProfileContentNormal.kt` | 282 |
| `UserProfileContentExpanded` 宽屏 Tab 内容 | `UserProfileContentExpanded.kt` | 180 |
| `UserProfileToolbar` 拉黑菜单 + `ToolbarUserTitle` | `UserProfileToolbar.kt` | 168 |
| `UserProfilePageData` + `UserProfileTabRow` | `UserProfileTabs.kt` | 89 |

### 等价性与稳定性审计

1. 对 12 个迁移 symbol（页面、内容分发、弹窗/Preview、资料头、Divider、宽窄内容、Toolbar、Title、PageData、TabRow）做原块与现块归一化对比；除 `private` 提升为同模块 `internal` 外，函数/属性体逐行一致。
2. 公共参数类型保持原样：`ImmutableHolder<User>`、`Boolean`、`PagerState`、`ImmutableList<UserProfilePageData>` 与回调类型不变；未引入新状态包装或新重组语义。
3. `git diff --check` 干净；`settings.gradle.kts`、`libs.versions.toml`、`build-logic/**`、`:app`、`:core-*`、其他 feature、proto、Room schema、`version.properties` 相对派发基线零 diff。
4. feature-user user 域无 `SharingStarted.WhileSubscribed`、无 `project(":app")`；`EditProfileActivity` 调用与 `HostActionRuntime.copy` 调用保持原语义。

### 自验结果

| 门 / 审计 | 结果 |
|---|---|
| `ANDROID_HOME=$HOME/Library/Android/sdk ./gradlew assembleDebug` | PASS，最终 commit 复跑 BUILD SUCCESSFUL in 13s |
| `ANDROID_HOME=$HOME/Library/Android/sdk ./gradlew assembleRelease` | PASS，最终 commit 复跑 BUILD SUCCESSFUL in 1m 51s；`:app:minifyReleaseWithR8` 执行 |
| `ANDROID_HOME=$HOME/Library/Android/sdk ./gradlew testDebugUnitTest` | PASS，16 tests / 0 failures / 0 errors / 0 skipped |
| 公共 API 签名审计 | 公开/带 `@JvmName` 函数无缺失、签名无变化；仅私有实现按计划迁移为 internal |
| 红线 diff | proto、Room schema、`version.properties`、共享 Gradle 配置无 diff |
| MVI | 无 `SharingStarted.WhileSubscribed` |
| 依赖方向 | `:core-ui` 无 `project(":app")` |
| 行数 | `FeedCard.kt` 249 行（≤500） |

### 待总控处理

1. **测试依赖缺口**：`:core-ui/build.gradle.kts` 当前没有 `testImplementation(libs.junit.junit)`，而该文件是本 lane 清单外只读文件。总控补依赖后，请新增 4 条 `feedActionButtonCount` 纯映射测试：`"" -> null`、`"0" -> null`、`"12000" -> "1.2W"`、`"abc" -> "abc"`；补齐后本 lane 才可宣告“含新增测试”的完成口径。
2. `FeedCard` facade 仍承担原包公开 API 兼容层。后续若总控允许调用方批量切 `compose.feed` 包，可删除 facade；本轮按“调用方零修改”红线保留。
## Lane forum-page 报告（2026-12-05）

### 变换内容

以 `18338637` 为基线，对 `ForumPage.kt` 做 feature-forum 内结构拆解；页面入口、四类交互语义、协议参数和持久化排序逻辑保持原行为。原 1231 行拆为页面骨架与四个子组件文件：

| 原始职责 | 拆解归属 | 目标行数 |
|---|---|---|
| `ForumPage` destination / 生命周期加载 / snackbar 事件 / 历史 / 取关确认 / 全局事件 / scaffold 骨架 / 排序持久化函数 | `ForumPage.kt` | 417 |
| 头部占位、吧头像标题、进度、关注/签到按钮、 commented-out 统计卡 | `ForumHeader.kt` | 251 |
| 分享 / 发送到桌面 / Loading 占位 / 返回与吧内搜索 Toolbar / 菜单触发 / FAB 刷新、回顶、发帖 | `ForumChrome.kt` | 314 |
| 最新/精华 Tab 与 general tab 排序菜单 | `ForumTabs.kt` | 205 |
| 下拉刷新、fake loading、头部 nested scroll 折叠、Tab 行挂载、ThreadList / GeneralTabList pager | `ForumContent.kt` | 241 |

`ForumPage`、`ForumDetailPage`、`ForumRuleDetailPage`、`ForumSearchPostPage` 的 `@Destination` 注解、签名、参数默认值、deep link 均未改。公共组件参数收敛为 `String`、state holder、`PagerState` / `LazyListState`、`CoroutineScope`、`ImmutableHolder<ForumInfo>`、`List<FrsTabInfo>` 等稳定类型；头部折叠的 `heightOffset` / `headerHeight` 仍在页面层 `rememberSaveable`，子组件只接收 `MutableFloatState`。Tab 行的 `wrapContentWidth -> align` 修饰符顺序单独修正并保留原顺序。

### 拆解提交

`bc61d2c6` header、`4f531c8f` toolbar/loading chrome、`62c04eee` tab bar、`f9189754` FAB、`fd3431a4` collapsible content、`799ef14b` tab modifier order、`94f963b5` chrome/action 合并、`f74713a3` 移除已迁移 chrome imports、`99f51c76` 清理拆分后 imports。每个结构 commit 前后均跑 `:feature-forum:compileDebugKotlin`；最终代码收敛为 5 个文件、+1038/-841 行。

### Lane forum-page 自验结果

| 门 / 审计 | 结果 |
|---|---|
| `ANDROID_HOME=$HOME/Library/Android/sdk ./gradlew assembleDebug` | PASS，BUILD SUCCESSFUL in 25s |
| `ANDROID_HOME=$HOME/Library/Android/sdk ./gradlew assembleRelease` | PASS，BUILD SUCCESSFUL in 3m56s；`minifyReleaseWithR8` 执行，release `isShrinkResources=false` 未改 |
| `ANDROID_HOME=$HOME/Library/Android/sdk ./gradlew testDebugUnitTest` | PASS，16 tests / 0 failures / 0 errors / 0 skipped |
| destination 审计 | 四个 forum `@Destination` 签名 / route / deep link 不变 |
| MVI 审计 | feature-forum 无 `SharingStarted.WhileSubscribed`；共享 `BaseViewModel.uiState` 仍为 `SharingStarted.Eagerly` |
| 红线文件 | `version.properties`、Room schema、proto、`feature-forum/build.gradle.kts`、共享 Gradle 配置均无 diff |
| 依赖审计 | 无 `project(":app")` / `App` import；无其他 feature generated destination import |
| 文件粒度 | `ForumPage.kt` 417 行，新增子组件 205~314 行 |

### 当前状态 / 待总控处理

**FORUM-PAGE lane 完成，分支保持未合并、未 push。** 本轮无需共享禁区变更；原文件中 `LoadDistance` 与 commented-out 统计卡仍随现有域保留，后续 UI 清理可由总控统一裁决。`ForumContent` 使用调用方传入的 `accountTbs`，未把 `Account` 对象下探到子组件；若后续账号类型上收到 core，按总控统一契约收敛。
| 每个拆分 commit 后 `:feature-user:compileDebugKotlin` | PASS（共 5 个结构拆分提交均独立验证；中间边界失败已即时修正，未带入提交） |
| `ANDROID_HOME=$HOME/Library/Android/sdk ./gradlew assembleDebug --no-build-cache` | PASS，BUILD SUCCESSFUL in 1m 25s |
| `ANDROID_HOME=$HOME/Library/Android/sdk ./gradlew :feature-user:clean assembleRelease --no-build-cache` | PASS，BUILD SUCCESSFUL in 4m 24s；R8 执行，release minify=true / shrinkResources=false |
| `ANDROID_HOME=$HOME/Library/Android/sdk ./gradlew testDebugUnitTest` | PASS，16 tests / 0 failures / 0 errors / 0 skipped |
| generated destination | `UserProfilePageDestination` route 仍为 `user_profile_page/{uid}`，NavArgs 仍只有 `uid: Long` |
| 行数门 | `UserProfilePage.kt` 277 行，达标；新增文件 89~304 行 |

### 本轮提交

`4ec51813` 权限弹窗、`577e801b` 资料头、`21f167f9` 宽窄 Tab 内容、`2c43d50d` Toolbar、`c687a2b7` Tabs、`10c89c87` EOF 清理；台账提交随后落盘。不合并、不 push。

### 待总控处理

无新增共享边界缺口。原 `UserProfileToolbar`、`UserProfileTabRow`、`UserProfileDetail` 等文件内私有符号改为模块内 `internal` 以支撑同包文件拆分；不对外导出新 API，后续如进一步模块化可统一收口组件可见性。
## Lane P9 thread 报告（2026-12-05）

### 变换内容

1. **ThreadPage 拆解**：2181 → 600 行，页面骨架只保留初始化、state 收集、事件、下拉刷新与 scaffold 编排；TopBar、BottomBar、ThreadMenu、PostCard、Poll、FirstPost、Header、LoadPrevious、EmptyTip、Dialog/Effect、菜单与底栏回调、LazyList 内容分别收口到 16 个同包子组件/扩展文件。
2. **ThreadViewModel 拆解**：1325 → 497 行；Intent、PartialChange、Loading/Action Reducer、UiState/Event/模型、文件级 helper 独立文件。原嵌套 PartialChange 类型改为同包 top-level `internal sealed class`，仍统一实现 `ThreadPartialChange`；`ThreadPartialChangeProducer` 的映射分支与 reduce 顺序零变化。
3. **MVI 红线**：`ThreadViewModel.uiState` 保持 `stateIn(viewModelScope, SharingStarted.Eagerly, initialState)`；无 `WhileSubscribed`。
4. **关键测试**：新增 8 条 reducer 单测，覆盖 Init 成功/失败、Load start、Thread Agree start/success、Post Agree success、DeletePost 成功、DeleteThread 失败。测试是新增行为事实锚点，不改变业务分支。
5. **依赖最小适配**：`feature-thread/build.gradle.kts` 新增 `testImplementation(libs.junit.junit)`，用于满足任务书要求的 thread reducer 单测；不改共享版本表。

### 拆解映射

| 原文件段 | 拆后文件 |
|---|---|
| Page chrome/controls/contracts | `ThreadPageContracts`、`ThreadPageUiControls`、`ThreadLoadMoreIndicator`、`ThreadTopBar`、`ThreadBottomBar`、`ThreadMenu` |
| Page card/poll/list | `ThreadPollWidget`、`ThreadPagePostCards`、`ThreadFirstPostItem`、`ThreadHeaderItem`、`ThreadListItems`、`ThreadLazyListItems` |
| Page effect/actions | `ThreadPageDialogEffects`、`ThreadMenuActions`、`ThreadBottomBarActions` |
| ViewModel contract | `ThreadUiIntent`、`ThreadPartialChange`、`ThreadUiState`、`ThreadViewModelHelpers` |
| ViewModel reducer | `ThreadPartialChangesLoading`、`ThreadPartialChangesActions` |
| ViewModel producer | `ThreadViewModel`（497 行） |

### 三道门

| 门 | 结果 |
|---|---|
| `assembleDebug` | PASS，31s |
| `assembleRelease` | PASS，2m10s；R8 执行；`shrinkResources=false` 未改 |
| `testDebugUnitTest` | PASS，16s；feature-thread 8/8 tests |
| 行数 | `ThreadPage.kt=600`、`ThreadViewModel.kt=497` |
| 红线审计 | 无 `WhileSubscribed`；proto/Room schema/`version.properties` 无 diff；`@Destination` 参数与 deep link 未改；无 feature→feature/app 反向依赖 |

### 本轮代码提交

`9561cc0b` page chrome、`d1f6e381` poll、`68208644` post cards、`c75760cd` lazy sections、`a98c40b5` dialog effects、`faee3532` imports、`f9c62494` menu actions、`17bd4439` scaffold/list、`b4858303` page 压行、`3322d42a` VM contracts、`9da87818` reducer tests。

### 待总控处理

1. **feature 测试依赖归属**：本 lane 在 `feature-thread/build.gradle.kts` 追加 `testImplementation(libs.junit.junit)`。任务书清单位置为最小必要适配；若总控希望测试依赖进入 feature convention plugin，请将该行上收并删除模块级重复。
2. **原嵌套 PartialChange API 名称**：`Init`、`Load`、`AgreePost` 等由 `ThreadViewModel.ThreadPartialChange.Init` 变为同包 top-level `internal Init`。模块外无访问面；总控合并时确认无反射/源码级旧路径依赖。
3. **PostCard 提取为显式参数闭包**：ThreadMenu/BottomBar/PostCard 的业务动作由局部闭包改为组件参数。未改协议与交互，但建议总控在真实 thread/subPosts 页冒烟一次。

## P10 性能基线（2026-12-05）

### 测量手段裁决

不新建 benchmark 模块；本机已有无线 ADB 真机，直接用 `adb shell am start -W`、`dumpsys gfxinfo`、`dumpsys meminfo` 建立低成本可复跑基线。设备为 vivo `V2548A`（Android 17，debug build），`MainActivityV2` 冷启动；帧率窗口为主页 12 次垂直滚动（144Hz 显示模式）。宏基准/Profiler 留给后续需要归因单帧耗时或启动 CPU 火焰时再引入。

### 基线数据

| 指标 | 基线 |
|---|---|
| 冷启动 TotalTime | 6 次 COLD：977/995/984/964/960/968ms，中位数 **973ms** |
| 冷启动 WaitTime | 同批次 979/997/985/967/962/970ms，中位数 **976ms** |
| 修复后单次复验 | `NotifyJobService` 注入修复后 COLD TotalTime **991ms** / WaitTime **993ms** |
| 滚动帧吞吐 | 1224 frames / 约 14s 窗口 ≈ **87.4 fps**（含滚动间歇） |
| Janky frames | **4 / 1224 = 0.33%**；legacy 34 = 2.78% |
| 帧耗时 P50/P90/P95/P99 | 5 / 8 / 9 / 32ms |
| deadline missed | 4 |
| 内存（主页滚动后） | TOTAL PSS **295,285 KB**；TOTAL RSS 468,676KB；Swap PSS 140KB |

### 边界

1. debug build 未做 R8/Baseline Profile，数据代表当前 debug 基线，不代表 release 上限。
2. 真机后台已有账号数据；启动包含该状态，不是空白首装。
3. 帧窗口含输入间歇，`87.4 fps` 是吞吐而非连续满帧率；优化对比必须保持同一脚本/设备/刷新率。
4. `NotifyJobService` 在基线期间暴露未注入 `ITiebaApi` 的崩溃，已按 `cf70855a` 修复。

## P11 性能优化报告（2026-12-05）

### 启动路径

| 变换 | 提交 | 结果 |
|---|---|---|
| `AppIconUtil.setIcon()` 从 `onCreate` 主线程移到 `app-icon-init` 后台线程 | `9d23f65e` | Android 35 emulator debug 冷启动中位数 **1642ms → 1542ms（-100ms / -6.1%）**；6 次 COLD：1522/1673/1562/1514/1600/1488ms |
| 不采纳延迟 `AppConfig.init` / `AccountUtil.init` | 无 | 两者供首批网络协议与账号态使用；提前后台化会改变首屏请求字段和登录态时序，无等价保障 |

### Baseline Profile

| 状态 | 冷启动中位数 | 备注 |
|---|---|---|
| release 无手工 profile | 526ms | 6 次 COLD：574/522/520/500/530/536ms |
| release + `app/src/main/baseline-prof.txt` | **515ms** | 6 次 COLD：535/481/489/536/495/537ms；**-11ms / -2.1%** |
| Profile 体积 | APK 内 `assets/dexopt/baseline.prof` 17,713 字节 | 覆盖 App / MainActivity / initializer / 启动 API 装配类 |

提升幅度较小，处于同机噪声边缘；保留原因是启动类加载路径收益方向明确、体积成本可忽略。后续若引入 Macrobenchmark，应重新生成方法级 profile 并复测。

### Compose 稳定性审计

1. 拆分 lane 保留 `FeedCard` 原公开 facade、签名、默认值和 `@JvmName`；`ThreadPage`/`ThreadViewModel` 只下拆内部实现，不改变 MVI 语义。
2. `media` 参数继续 `ImmutableList<ImmutableHolder<Media>>`；关键 state/list 走既有 immutable 模型，proto 包路径仍在全局 stability 配置内。
3. 采纳的重组健康观测来自合并后真机主页滚动：1224 frames、janky 0.33%、P50/P90/P95/P99 = 5/8/9/32ms。无拆分前帧数据，因此不声称“重组优化提升”；该数据是后续回归阈值。

### 未采纳 / 后续

- `feedActionButtonCount` 已用 4 条单测锁定行为，无需额外 UI 重组优化。
- Baseline Profile 现为手工类级 seed；后续可用 Macrobenchmark 生成方法级 profile。

## P12 收尾报告（2026-12-05）

### P9 合并与旧→新映射总表

| Lane | 合并 | 源文件旧 → 新 |
|---|---|---|
| FEEDCARD | `a782806c` | `FeedCard.kt` 1109 → 249 行 |
| FORUM-PAGE | `1c8b45e6` | `ForumPage.kt` 1231 → 417 行 |
| USER-PROFILE | `130fbd2d` | `UserProfilePage.kt` 1194 → 277 行 |
| THREAD | `a4ebfebc` | `ThreadPage.kt` 2181 → 600 行；`ThreadViewModel.kt` 1325 → 497 行 |
| APP-INITIALIZER | 主线直接提交 | `App.kt` 937 → 311 行；`AppInitializers.kt` 142 → 11 行 |

### 收口裁决

1. **JUnit 依赖**：不上收 convention。当前仅 `feature-thread` / `core-ui` / `app` 有单测源码；给六域统一注入会让四个无测试 feature 携带未用 test scope。待第二个 feature 补测试后，再上收到 `tieba-android-feature`。
2. **嵌套 PartialChange**：全仓源码 grep 无 `ThreadPartialChange` 反射、`Class.forName`、`ServiceLoader` 或旧 `ThreadPartialChange.Load` 类 qualified 调用；现为 top-level `ThreadPartialChange` + top-level `internal sealed class` 变体，同包 internal 可见性足够。
3. **FeedCard facade**：保留。删除需批量切全部调用方 import，属于后续 API 收口，不属于本轮死代码。
4. **死代码清理**：删除 `App` 无引用的 `PhotoViewActivity` / `RouteRuntime` import 与 `TAG`；确认 `stash list` 为空，前任 `MiscPostCard` stash 已在 `60f9fa54` 恢复后删除。

### 最终门

| 门 / 审计 | 结果 |
|---|---|
| `clean assembleDebug` | PASS（最终 2m9s 综合门内） |
| `assembleRelease` | PASS，R8 执行，`isShrinkResources=false`，APK 含 baseline profile |
| `testDebugUnitTest` | PASS，含 `core-ui` 4 条 feed count 测试与 thread reducer 测试 |
| MVI grep | 无 `stateIn(...WhileSubscribed...)` |
| proto / Room schema / version.properties | P9/P10/P11/P12 无 diff |
| core/feature→app | 无 `project(":app")` |

### 真机冒烟清单（待执行）

1. 帖子详情：进入、楼内图片、点赞、回复、子帖展开、沉浸模式。
2. 首页 Feed：刷新、图片/视频卡片、视频全屏、转帖预览。
3. 动态主题：亮/暗、AMOLED、自定义色、半透明主题切换后重启。
4. 小组件：热门话题窄版/宽版添加、手动刷新、点击跳转。
5. Settings：主题、图片加载、字体缩放、通知、应用图标变更。
6. 搜索：贴吧、帖子、用户、历史记录。
7. Forum：进入、刷新、排序筛选、签到、关注；已观察游客模式打开数秒后进程静默消失（logcat/DropBox 无痕迹，疑 vivo 系统管控），登录态下需重点复测。
8. User：资料、关注/粉丝、拉黑、编辑入口。

### 当前状态（最终）

**P8、P9 完成；P10 基线、P11 可证优化、P12 收尾完成。** 本轮在 `feature/arch-refactor` 保持单一主线，四条 lane merge 均为 no-ff，最终工作区干净。

## API facade 绑定缺陷修复（2026-12-05）

### 缺陷与根因

真机冒烟出现 ForumPage 列表空白和 `TiebaApi` `lateinit delegate` 崩溃。复审代码后，根因不是“provider 中完全没有 bind”——原 provider 已有 `MixedTiebaApiImpl.also(TiebaApi::bind)`——而是该 provider 处于 Hilt lazy 语义下：`ForumThreadListViewModel` 等核心调用点是零构造依赖的 `@HiltViewModel`，首帧协程直接走 object repository / `TiebaApi.getInstance()`，没有任何早期注入强制实例化 `ITiebaApi` provider。因此绑定语句直到后续某个注入点才可能执行，启动/进吧时序下为时已晚。`NotifyJobService` 注入修复只堵住 JobScheduler 这一个入口，没有解决 App 启动期的 eager 绑定缺口。

### 修复

1. `TiebaApiModule.provideTiebaApi()` 改为显式 `val impl = MixedTiebaApiImpl; TiebaApi.bind(impl); return impl`，消除 `also(::bind)` 的语义歧义。
2. `App` 注入 `@Inject lateinit var tiebaApi: ITiebaApi`，在 `super.onCreate()` 后立即 `check(::tiebaApi.isInitialized)`。Hilt Application 字段注入强制创建 singleton provider，绑定在所有启动协程、认证链路、页面 ViewModel 之前完成。

### 消费点审计

全仓源码 grep `TiebaApi.getInstance` 共命中 40 个消费文件（feature-forum/main/misc/search/thread/user 与 app utils/widgets）。所有路径均晚于 `App.onCreate` 的 Hilt 字段注入：

| 时序敏感路径 | 审计结论 |
|---|---|
| `AccountAuthGatewayBridge` / core-data auth | `App.onCreate` 在 `AccountRuntime.authGateway` 赋值前先完成 provider 注入与 `check` |
| Glance `HotTopicWidget` | receiver 唤起进程时先执行 `Application.onCreate`，Hilt App 字段注入先于 receiver 业务 |
| forum 全部 ViewModel / repository | 首帧 MVI 协程现在可安全读 facade |
| thread / reply / search / user / misc | 均在 Activity/ViewModel 生命周期内，晚于 App 注入 |
| `NotifyJobService` | 既保留自身 `ITiebaApi` 注入，又受 App eager bind 兜底 |

### 门

`clean assembleDebug assembleRelease testDebugUnitTest` PASS，BUILD SUCCESSFUL in 2m3s；release R8 执行且资源收缩关闭。真机安装复测请求被手机端拒绝，未记为 smoke PASS；等待编排者授权/复测 forum 列表与帖子回复。

## 登录空壳 Account 缺陷修复（2026-12-05）

### 缺陷证据

用户真机完整走通 WebView 手机号 + 短信验证码登录，百度侧成功，但 App 仍判定未登录。数据库证据：`accountData.xml` 的 `now=1`；`tblite.db` account 表 1 行 `bduss/stoken/cookie` 正常，但 `uid="0"`、`name=""`、`tbs=""`、`portrait=""`。用户两次复现。

### 根因

1. `AccountAuthGatewayBridge.fetchAccount()` 原实现构造 `uid="0"` 的默认 Account，`getUserInfoFlow` 失败时 `catch { emit(base) }` 把错误吞成空壳。
2. `AccountUtil.fetchAccountFlow()` 最终 zip 使用 `{ base, account -> account }`，直接丢弃 loginFlow 产出的 base；因此 gateway 空壳覆盖了有效登录数据。
3. `MixedAuthProfileApiImpl.loginFlow()` 是 Retrofit flow 直连，协议失败会正常抛错；但若协议成功却返回空 user，原链路没有身份校验，也会继续产空壳。

### 修复

1. `fetchAccount()` 移除 `catch { emit(base) }`；`getUserInfoFlow` 失败穿透到 LoginPage catch。返回前校验 `user.id > 0` 且 `name` 非空，否则抛错。
2. `AccountUtil.fetchAccountFlow()` 第一段 zip 后校验 loginBean 身份与 tbs；最终 zip 改为显式合并：以 loginFlow/base 保留既有 profile、uuid、zid 等数据，用 gateway fetch 结果补全/覆盖身份字段，再整体校验。
3. 入库前防御校验 `uid.toLong() > 0`、`name.isNotBlank()`、`tbs.isNotBlank()`；不满足抛 `TiebaLocalException("登录结果缺少用户身份")`，不会调用 `newAccount` 入库。
4. 新增 `core-data` 2 条身份合并/空壳防御单测；`core-data` 补 JUnit test scope。

### 门 / 回归

| 门 / 审计 | 结果 |
|---|---|
| `clean assembleDebug` | PASS（最终 2m11s 综合门内） |
| `assembleRelease` | PASS，R8 执行，`isShrinkResources=false` |
| `testDebugUnitTest` | PASS，含 thread reducer、core-ui feed count、core-data account identity |
| 空壳 fallback grep | `catch { emit(base) }` 无命中 |
| proto / Room schema / version.properties | 本轮无 diff |

真机重登由编排者安排用户复测；预期协议/资料拉取失败时 LoginPage 显示“登录失败：原因”，成功时入库完整 uid/name/tbs/portrait。

## 批量真机缺陷修复 D5/D6/D7（2026-12-05）

### D5：登录请求失败被 ConnectivityInterceptor 遮蔽

#### 缺陷
用户 5G 在线、其他请求正常，但登录报“登录失败：未知错误”。日志 14:38:31 显示 `NoConnectivityException(message=无互联网连接)`，无 `Caused by`；真实 IOException 在 branch 2 被包装后丢失。

#### 根因与裁决
1. 原拦截器用 `NetworkRuntime.isNetworkConnected()`，App 绑定的是 top-level `isNetworkConnected()`，该函数要求 `NET_CAPABILITY_VALIDATED`。系统校验态瞬时为 false 时，真实底层 IOException 会被错误归类为无网并遮蔽。
2. 裁决：拦截器内不能只凭 VALIDATED 判定“无网”。这里改绑 `NetworkUtil.isNetworkConnected(context)`（active network `isConnected`），作为拦截器分类用的低层接口连通兜底；只有低层确实离线才包装 `NoConnectivityException`。这样校验态抖动时不会吞掉原始异常，真实错误继续穿透到 LoginPage catch。
3. `PARTIALLY_VALIDATED` 不采用：public Android SDK 无稳定可见常量；与其扩大“无网”分类，不如让未确认连通态保留原始异常。

#### 修复
- `ConnectivityInterceptor` 两个包装分支都调用 `initCause(original)`。
- branch 2 增加 `Log.w(TAG, "ConnectivityInterceptor masked: <class>: <msg>", original)`，下次登录可直接抓真实根因。
- `CoreRuntimeBindings` 将 `NetworkRuntime.isNetworkConnected` 从严格 VALIDATED 版本切到低层 `NetworkUtil.isNetworkConnected(context)`。
- 真实底层原因待用户下次登录复现后从 logcat 提取；当前不能声称已知真实网络根因。

提交：`1c84bed2 fix: preserve masked connectivity causes`。

### D6：`ForumHistoryExtra` 序列化器缺失

#### 缺陷与根因
14:19:45 报 `Serializer for class 'ForumHistoryExtra' is not found`。模型在 P5 已迁入 `:core-model` 且已有 `@Serializable`，但 `:core-model` 使用 `tieba-kotlin-jvm` convention，未应用 Kotlin serialization 编译插件，编译器不会生成 serializer，运行期查找失败。

#### 审计与修复
- `core-model` 内 kotlinx 序列化模型共 3 个：`ForumHistoryExtra`、`HistoryForumItem`、`ThreadHistoryInfoBean`，均已有 `@Serializable`。
- `EmoticonCache` 等其余 model 未发现 kotlinx JSON 消费点，不需要补。
- 给 `:core-model` 应用 `libs.plugins.kotlin.serialization`。
- 编译验证生成 3 个 `$$serializer` class，包含 `ForumHistoryExtra$$serializer`。

提交：`e7340f34 fix: enable core model serialization`。

### D7：UserViewModel Producer 空值炸断

#### 缺陷与根因
14:19:37 / 14:24:11 两次 `IllegalStateException: Required value was null`。实际类型位于 `feature-main` 的 main/user `UserViewModel`（非 `feature-user` 页面 ViewModel）：`UserPartialChangeProducer` 中 `checkNotNull(profile.data_?.user)`。部分响应/加载态下 `data_?.user` 可为 null，抛错进入异常路径导致该刷新流不产出有效 partial。

#### 修复
- 移除 `checkNotNull`。
- `user == null` 时返回 `Refresh.Failure("用户资料为空")`，不修改、不入库 account。
- 有 user 时保持原有字段映射、`DatabaseUtil.updateAccount` 与 `Refresh.Success` 语义。

提交：`1a3716a4 fix: handle missing user profile state`。

### 门 / 红线

| 门 / 审计 | 结果 |
|---|---|
| `:core-model:compileKotlin` | PASS，3 个 kotlinx serializer 生成 |
| `clean assembleDebug` | PASS（最终 2m53s 综合门内） |
| `assembleRelease` | PASS，R8 执行，`isShrinkResources=false` |
| `testDebugUnitTest` | PASS |
| MVI grep | 无 `stateIn(...WhileSubscribed...)` |
| core/feature→app | 无 `project(":app")` |
| proto / Room schema / version.properties | 本轮无 diff |

### Lane P9 thread 真机回归修复（2026-12-05）

- **定位**：对比基线发现拆分时 `ThreadLazyListItems` 丢了正序/倒序分支中的 `latestPosts(true)`；`ThreadListItems` 空 tip 在 Lazy item 中继续用 `Modifier.fillMaxSize()`，无限高约束下存在崩溃面；`ThreadViewModel` 的 `@Stable/@HiltViewModel` 在 helper 抽取时被误删，可能退化为非 Hilt 构造路径。
- **修复**：恢复倒序最新回复分支；空 tip 改用 `LazyItemScope.fillParentMaxSize()`；`MyLazyColumn` 显式 `fillMaxSize()`；恢复 ViewModel Hilt 注解。未改 `PbPageRepository.pbPage` 请求参数和 reducer 分支。
- **测试补充**：新增 Load 成功消费 post list、Load 失败进入 error 状态两条 reducer 断言，feature-thread 合计 10 tests / 0 failures。
- **复验**：`assembleDebug`、`assembleRelease`（R8）、`testDebugUnitTest` 三道门全绿；修复 commit `2a450734`。

### Lane P9 thread 回复列表二次修复（2026-12-05）

- 审计确认：`ThreadUiState` 的回复列表字段始终是 `data`，`ThreadLazyListItems` 消费并渲染同一字段；`Load.Success` 仍写入 `data`，与分叉点 `54681afc` 的参数顺序、`post_list` 过滤、`floor != 1` 规则一致。
- 找到的静默断点在 `PbPageRepository` 协议后处理：若 `post.author` / `subPost.author` 为空且 `user_list` 没有对应 id，原 `first { ... }` 会抛 `NoSuchElementException`。该异常在 ViewModel `catch` 中转为 `Load.Failure`，所以协议层没有 decode/FailureResponse 异常日志，UI 保持空回复态。
- 修复：作者查找改为 `firstOrNull`，缺失时用 `User(id = authorId)` 兜底，保证响应继续进入 `Load.Success -> ThreadUiState.data`；楼中楼同样兜底。
- 增加临时定位日志：`ThreadViewModel` 记录 pbPage 成功时的 rawPosts/replies 数量、失败时的完整异常；repository 记录 user_list 缺 author 的 post id。
- 复验：`assembleDebug`、`assembleRelease`（R8）、`testDebugUnitTest` 全绿；feature-thread reducer 10/10 PASS。修复 commit：`d788a071`。

### 总控合并（2026-12-05）

`feature/refactor-lane-p9-thread` 的 4 个收尾 commit 已合入 `feature/arch-refactor`，合并 commit `efe50beb merge: integrate p9 thread list fix`。仅 `REFACTORING.md` 文末发生同位追加冲突，已按两侧历史完整保留；thread 代码无冲突。合并后以主仓统一三道门为准。

## D12 真根因修复：ProtoText 无限递归（2026-12-05）

thread lane 的定位日志确认 pbPage 协议已成功（`rawPosts=17, replies=16`），随后后处理抛 `StackOverflowError`。真实递归闭环是：

1. `CoreRuntimeBindings` 的宿主实现写成了 `ProtoTextRuntime.plainText = { contents -> contents.plainText }`。
2. `DataExtensions.plainText` 又委托回 `ProtoTextRuntime.plainText`。
3. 扩展函数与宿主绑定互相指向同一 runtime lambda，栈帧在 `getPlainText` / `CoreRuntimeBindings$bindCoreRuntime` lambda 间无限增长，导致 `StackOverflowError`。
4. 该异常进入 `ThreadViewModel.Load.Failure`，表现为回复列表空态；此前 347/388 条回复却空白的同模式现象由此解释。

### 修复

提交 `991a8ef0 fix(core): break plain text recursion`：

1. 新增宿主侧基例 `protoPlainText(contents: List<PbContent>)`，直接使用 core-ui 的 `List<PbContent>.renders`，再 `joinToString("\\n") { it.toString() }`。
2. `CoreRuntimeBindings` 绑定改为 `ProtoTextRuntime.plainText = ::protoPlainText`，删除会重新派发 runtime 的 `contents.plainText` 回调。
3. 该实现保留分叉点原版 `plainText = renders.joinToString("\\n") { it.toString() }` 语义；`renders` 只读取 proto fragment 原始字段并构造 render，不再进入 `plainText` runtime。
4. 新增 `CorePlainTextRuntimeTest`：安装 `::protoPlainText` 后构造带 `text` fragment 的 `Post`，断言 `post.content.plainText` 返回原始文本，证明宿主基例可完成、无 runtime 回环。

提交：`991a8ef0 fix(core): break plain text recursion`。

### D10/D11/D12 真机验证（2026-12-05）

用户真机复测三项全部通过，确认 D10/D11/D12 是 `ProtoTextRuntime.plainText` 绑定递归这一根因的三个症状，`991a8ef0` 后症状全部消失：

| 页面 / 链路 | 复测结果 | 结论 |
|---|---|---|
| 帖子回复列表 | 120 条回复完整渲染；楼中楼引用卡、楼层号、属地、点赞均正常 | D12 plainText 递归修复生效 |
| 通知页 | 正常渲染历史通知列表 | D11 与 D12 同根因；plainText 递归波及通知 proto 渲染，修复连带生效 |
| 搜索页 | 正常渲染；搜人实时结果返回 | D10 同根因连带修复生效 |

处置记录：

1. D10/D11 新增的 `SearchViewModel`、搜索子域、`NotificationsListViewModel` 失败日志全部保留，作为静默失败回归哨兵。
2. 通知权限已通过 adb 授权。
3. 用户登录态经 `install -r` 覆装后保留，验证通过。
### 评论按钮崩溃修复（2026-12-05）

- **定位链路**：`ThreadBottomBarActions.onClickReply -> RouteRuntime.navigateReply -> ReplyPageDestination -> ReplyPageContent`。底部“评论一番”打开的是 Compose Destinations bottom-sheet，回复输入区多行编辑框带 `verticalScroll`。
- **根因**：sheet 内容父级使用 `wrapContentHeight`，输入 Box 再进入 `verticalScroll`；原 `requiredHeightIn` 的约束语义在无限高 sheet 约束下仍触发了本次真机上的 `ScrollNode.measure` 崩溃。最小修复是把输入 Box 改为普通 `heightIn(min = minResult, max = maxResult)`，让 `verticalScroll` 前拿到明确有限高度。
- **同类模式穷举**：
  - `ReplyPage.kt`：bottom-sheet 内 `verticalScroll`，已修复。
  - `ThreadListItems.kt`：Lazy item 空 tip 显式 `TipScreen(scrollable = false)`，无 sheet 内滚动。
  - `CopyDialogPage.kt`：Dialog destination 外层 `fillMaxSize`，内部滚动列使用 `weight(1f)`，父级约束有限，不修。
  - `TipScreen` 默认可滚动的调用点（StateScreen/Error/Home/UserPost）都在 `fillMaxSize` 或 StateScreen 有界容器内；thread 空 tip已显式关闭滚动。
  - 普通 Page 内 `verticalScroll`（Home/User/Forum/Settings/Search 等）父级均为 Scaffold/Box 有界约束，不在 sheet/dialog 无限高场景。
- **门禁**：`assembleDebug` PASS、`assembleRelease` PASS（R8 执行）、`testDebugUnitTest` PASS。代码修复 commit：`84931dff`。

### 话题榜组件重做（vivo 原子组件兼容）（2026-12-05）

- **为什么重做**：旧版 `provideGlance` 在无缓存时先等 `topicListFlow` 网络返回才 `provideContent`，vivo OriginOS 的 widget 绑定窗口内迟迟收不到 RemoteViews，表现成选择器预览空白和「无法添加小部件」。旧版也没有 override Glance 1.1+ 的 `providePreview`，并且 `LazyColumn` 在 OriginOS 属于高风险第三方桌面兼容面。
- **缓存优先**：新增 `HotTopicWidgetRepository`，协议成功结果序列化成 `HotTopicWidgetCache` 后写入 app DataStore。`provideGlance` 只先读缓存并立刻 `provideContent`；缓存损坏或缺失显示打开 app 的空态，绝不阻塞在网络。
- **异步刷新**：首帧后由 `HotTopicWidgetRefresher` 延迟 750ms 拉一次（仍受 45 分钟时效约束），成功写缓存并通过 `GlanceAppWidgetManager.update` 刷新全部已放置实例；失败保留旧缓存。App 打开时 `MainActivityV2` 调度 `HotTopicWidgetWorker`，另有 WorkManager 45 分钟周期兜底，网络约束 + 退避重试。
- **静态预览**：`HotTopicWidgetBase.providePreview` 用 `HotTopicWidgetPreview` 固定 5/8 条样本渲染，Android 12+ 选择器不读缓存也不联网；provider XML 继续保留 `previewLayout` 作为低版本/桌面兜底。两个 XML 同步改成新版静态外观。
- **OriginOS 兼容**：移除旧版 `LazyColumn`、逐条点击和刷新按钮。窄版固定前 5 条单列；宽版固定前 8 条并按两列（每列 4 条）布局。整卡统一发 `tblite://hot_page`，`MainActivityV2.checkIntent` 映射到现有 `HotPageDestination`。Receiver 类名和 Manifest receiver 声明保持不变。
- **行为等价**：数据仍来自同一 `TiebaApi.topicListFlow()`，先保留主 `topic_list`，再按 topic id/topic name 去重补齐 `topic_bang` 可跳帖条目；展示字段仍是 topic 名、讨论数短文案和排名。
- **文件清单**：`widgets/HotTopicWidget.kt`（完全重写）、`widgets/HotTopicWidgetModels.kt`、`widgets/HotTopicWidgetRepository.kt`、`widgets/HotTopicWidgetPreview.kt`、`widgets/HotTopicWidgetWorker.kt`、`MainActivityV2.kt`、两个 provider XML、两个 preview layout、`app/src/test/.../HotTopicWidgetCacheTest.kt`。
- **红线核对**：`initialLayout` 仍是 `glance_default_loading_layout`；未改 `version.properties`、release `shrinkResources`、proto 包路径、Room schema；无 feature→app 依赖；只复用 DataStore/WorkManager/Glance/kotlinx-serialization 既有依赖。

### 话题榜真机反馈修复：逐条跳转与自适应高度（2026-12-05）

- **逐条跳转恢复**：每条话题现在独立 `clickable(actionStartActivity(topicIntent(...)))`。`topic_bang` 条目保留 `topic_tid`，有 tid 直走原版 `com.baidu.tieba://unidispatch/pb?tid=`；主榜 `topic_list` 的 Wire proto 类型 `NewTopicList` 经源定义核对只声明 `topic_id`，没有 `topic_tid`，所以按原版回落 `tblite://topic?topicId=&topicName=`。两个 id 都缺失时才打开热榜页。整卡兜底进热榜页保留。
- **空白区域**：两个 widget 都改用 `GlanceAppWidget.SizeMode.Responsive`，`provideContent` 里读取 `LocalSize.width` 后按 widget 宽度分档：Compact `<230dp` 渲染 3 条，Medium `<300dp` 渲染 5 条，Expanded `>=300dp` 渲染 8 条并双列。列表容器与每个 item 都加 `defaultWeight()`，让条目均分 header 以下剩余高度；行间距仍保留 6dp。
- **已有实例更新**：`HotTopicWidgetWorker` 在 App 打开时仍用 REPLACE 强制刷新一次，`HotTopicWidgetUpdater.updateAll` 会分别查窄版/宽版 Glance id 并 `update`，因此安装新包后打开 App 即可推送新 RemoteViews。
- **OriginOS「原子组件」确认项**：真机反馈 widget 添加成功但“原子组件”区域看不到。判断为 vivo OriginOS 生态位限制：第三方标准 AppWidget 只进入“应用挂件/桌面小部件”选择器，不能冒充 vivo 原子组件；这不按缺陷修改。
- **测试补充**：缓存/预览单测扩展到 6 条，新增 Compact/Medium/Expanded 分档断言和 `SizeMode.Responsive` 三个槽位（180/280/360 × 150dp）断言。

### 话题榜任意高度空白修复（2026-12-05）

- **根因更正**：上一版 `SizeMode.Responsive` 只为 150dp 槽位生成版式；纵向拉伸后 launcher 可能继续复用矮槽位，`LocalSize` 不一定是真实高度，因此仍渲染固定条数并留下空白。单列 `defaultWeight` 链路本身存在（列表容器和每个 `TopicRow` 都是直接 child），但在 150dp 版式里只能填满槽位高度，填不满已拉大的桌面容器。
- **实际尺寸渲染**：改用 `GlanceAppWidget.SizeMode.Exact`，`provideContent` 直接读取 `LocalSize.width + height`。宽度继续分 Compact/Medium/Expanded；Expanded 双列，前两类单列。
- **高度算行**：按 widget 高度扣除 padding、header、5dp 间距，再用文本行高 + 6dp 行距估算容量；正常 150dp 高可渲染 5 条，225dp 高 8 条，300dp 高 12 条。行高额外读取 `LocalDensity.fontScale`，系统字体放大时同步降低容量，避免溢出。
- **所有分支填满**：单列列表容器和每行 `defaultWeight()` 均分剩余高度；双列外层 `Row`、两列 `Column`、每行 `defaultWeight()`。双列每列行数按 `ceil(total / 2)` 动态切分，排名按动态行数计算。
- **数据池扩容与旧缓存补拉**：缓存从 8 条扩到 30 条；`refreshNeeded` 在时间过期或旧缓存不足 30 条时补拉。已放置实例打开 App 后 Worker REPLACE 强刷，成功后统一 update 推送新 RemoteViews。
- **静态预览**：窄版 XML/预览样本恢复为正常高度下的 5 条，与实际首屏一致。
- **测试**：新增实际高度容量（150/225/300/500dp）、缓存上限、字体缩放、旧短缓存补拉断言。

### 话题榜 Exact 渲染 LocalOwner 崩溃修复（2026-12-05）

- **真机定位**：`adb logcat` 完整堆栈显示 `CompositionLocal LocalOwner not present`，帧为 `HotTopicWidgetBase.provideGlance$lambda$2`；上游是 Glance `SizeBox`/`ForEachSize`。问题不是 `LocalSize`——它由 Glance 显式 provide——而是 Exact 改造时在 `provideContent` 内读取了 Compose UI 的 `androidx.compose.ui.platform.LocalDensity.current`。Glance 组合环境没有 Compose UI owner，因此抛错并让 `SessionWorker` FAILURE。
- **修复**：保留 `SizeMode.Exact` 和真实 `LocalSize` 行数计算；把字体缩放改为在 `provideContent` 外从 `context.resources.configuration.fontScale` 读取，再传入组合。删除 `LocalDensity` 依赖，确保 widget 内容只依赖 Glance locals + 普通 Compose runtime。
- **验证要求**：真机复测需确认不再出现 `LocalOwner not present` / `SessionWorker FAILURE`，并继续覆盖正常高、拉高后的单列与双列。

### 话题榜拉伸尺寸回调兜底（2026-12-05）

`HotTopicWidgetReceiverBase` 覆盖 `onAppWidgetOptionsChanged`：先调用 Glance 原生 resize 处理新 options，再按 `GlanceId` 强制 update 一次；两个 provider Manifest 同步声明 `APPWIDGET_UPDATE_OPTIONS`，覆盖 vivo 拉伸后不主动触发重渲染的场景。
### D15/D16/D17 帖子 UI 改动（2026-12-05）

| 任务 | 实现与提交 | 影响边界 |
|---|---|---|
| D15 楼主标签截断 | `f71714f4`：`buildChipInlineContent` 对 CJK 文本测量宽度加 25% placeholder 余量，避免“楼主”最后一字被 inline placeholder 裁切。 | 共享 chip 渲染；不改文案、数据、点击行为。 |
| D16 查看全部楼中楼改为底部面板 | `cf295f8a`：`SubPostsRouteRequest` 增加 `isSheet`；ThreadPage 内“查看全部”(`subPostId == 0`) 设置 `isSheet=true`；App 宿主据此路由到既有 `SubPostsSheetPageDestination`。正常点击单条楼中楼仍走原页面路由。 | 复用既有 `SubPostsContent`/`SubPostsViewModel` 加载、分页、点赞、回复、删除逻辑；仅切换展示路由形态；返回/下滑由既有 bottom sheet 手势承接。 |
| D17 楼中楼层号标签 | `7b5f1f5b`：`UserNameText` 支持通用 `floorLabel` inline chip；楼中楼列表按 `SubPostList.floor` 传“2楼/3楼”。 | 标签样式复用现有 chip 组件；不影响内容渲染、排序、分页。 |

### 门禁
`assembleDebug` PASS；`assembleRelease` PASS（R8 执行）；`testDebugUnitTest` PASS；feature-thread reducer 10/10 PASS。`ThreadPage.kt=600`，`ThreadViewModel.kt=507`（本轮 D15-D17 未触碰这两份聚合文件行数目标外的核心主体）。

### D15 二次修复：作者 chip 改为普通组件（2026-12-05）

- **第一版无效原因**：仍依赖 `InlineTextContent` placeholder。原实现把 `TextMeasurer` 的文本宽度换算成 placeholder 宽度后，再由 inline placeholder 反向约束真实文本/背景绘制；真机上 CJK 文本的测量宽度与 inline placeholder 实际布局宽度不完全一致，25% 余量仍不足以保证「楼主」完整渲染。同屏「小吧主」因该链路按不同 alternateText/内容路径渲染，表现不一致，也说明该方案对短 CJK chip 不稳定。
- **二版修复**：放弃 `UserNameText` 内的 inline content 路径，改为普通 `Row + Text + background`。新增 `AuthorChip`，以独立 Compose 节点渲染 level / bawu / floor / LZ 标签；`Text` 自身按内容测量，不再受 inline placeholder 宽度约束。长用户名 `weight(1f, fill=false)` + ellipsis，标签不可压缩。
- **验证标准**：「楼主」「小吧主」、楼层号、等级 chip 均为真实 `Text` 节点，无 inline placeholder 截断；视觉上保持圆角背景和紧凑行内排列。
- **门禁**：`assembleDebug` PASS；`assembleRelease` PASS（R8 执行）；`testDebugUnitTest` PASS；feature-thread reducer 10/10 PASS。修复 commit：`23dc0d67`。

### D15b/D19/D20 楼中楼预览补修（2026-12-05）

| 任务 | 实现 | 关键边界 |
|---|---|---|
| D15b 引用卡「楼主」仍截断 | `4f11a35a`：楼中楼预览不再把作者/LZ chip 塞进 `AnnotatedString.inlineContent`。新增 `SubPostList.getContentOnlyText()`，ThreadPage 预览的 `SubPostItemData.subPostContent` 只承载正文；`ThreadPostCard.SubPostItem` 用普通 `Row + Text + AuthorChip` 单独渲染作者和「楼主」。 | 只改 ThreadPage 预览组装；完整楼中楼页原 `getContentText()` 保持不动。 |
| D19 预览子回复者楼层标签 | `df783635`：预览作者行按 `SubPostList.floor` 渲染「N楼」，复用 `AuthorChip`。 | 样式与作者行 chip 一致；不改 pbFloor 数据、分页和排序。 |
| D20 楼中楼入口统一弹层 | `dd3cd814`：`ThreadPagePostCard` 内所有 `onOpenSubPosts` 传入 `isSheet=true`，覆盖“查看全部”和点击任意预览子回复。全仓 grep 确认 thread 域只有这一处打开楼中楼入口。 | 继续复用既有 `SubPostsSheetPageDestination`/`SubPostsViewModel`；只改路由展示形态。 |

全仓 grep 结果：`navigateSubPosts` 业务调用只在 `ThreadPagePostCards.kt`；`SubPostsPage` 内部的 `PostCard` 是楼中楼页自身内容，不在 thread 域入口集内。楼中楼数据加载、分页、点赞、回复、复制、删除逻辑无 diff。

### 门禁
`assembleDebug` PASS；`assembleRelease` PASS（R8 执行）；`testDebugUnitTest` PASS；feature-thread reducer 10/10 PASS。

### 五项真机回归修复：chip 内联化 / 收藏空态 / 弹层形态 / Widget 拉伸 / 通知权限（2026-12-05）

| 问题 | 根因（真机定位） | 修复 |
|---|---|---|
| 预览卡「楼主/楼层」chip 被裁切 + 版式回退 | `buildChipInlineContent` 用 LocalTextStyle（13sp 正文）测宽、再用占位高度反推渲染字号，测量与绘制口径不一致，CJK chip「楼主」被占位裁成「楼」；D15b 改堆叠布局又丢了「作者: 内容」内联格式 | 重写 `buildChipInlineContent`：用 chip 自身 11sp 样式实测文本宽度，占位宽=实测宽+水平 padding，内部文本同一字号渲染（测什么画什么）；预览卡恢复 `作者 [N楼] [楼主]: 内容` 内联段落（`SubPostItemData` 增加 `floorLabel`） |
| 预览/楼中楼缺楼层标签 | `SubPostList.floor` 服务端经常为 0，D17/D19 直接取字段导致 chip 不渲染 | 预览按顺序推导楼层（1 起），楼中楼列表按已加载累计序号兜底；5 楼真机验证「1楼/2楼/3楼」chip 完整 |
| 收藏帖进入显示「这里什么都没有」 | 收藏默认 `collect_thread_see_lz=true`，`lz=1` 请求只返回楼主楼层；楼主无回复的帖子出现误导性空态 | 只看楼主模式下空态改为「楼主在本帖暂无其他回复」+「查看全部回复」按钮（发 `LoadFirstPage(seeLz=false)`）；5 楼真机验证回复列表正常 |
| 楼中楼弹层全屏无弹层感 | `SubPostsContent` 根节点 `fillMaxSize`，sheet 目的地内容被撑满全屏 | `isSheet` 时根高度限制 `fillMaxHeight(0.8f)`；真机确认圆角弹层 + 上层蒙层与帖子可见 |
| Widget 拉长崩溃 | `logcat: IllegalArgumentException: Column container cannot have more than 10 elements`——拉伸后行数超 Glance 单容器 10 子元素上限（TopicRow+Spacer 计 2 子元素/行） | 行距折入行内 padding（每行 1 子元素），单列/双列均按 10 行分组嵌套 Column；30 条自然裁切，新增分组上限单测 |
| 通知权限弹窗悬停无系统框 | XXPermissions Fragment 路径在 vivo OriginOS 被静默吞掉（`onRequestPermissionStart` 后永不回调、系统框不出现） | 改用标准 `ActivityResultContracts.RequestPermission`（vivo 真机确认系统框正常弹出）；拒绝后 7 天冷却的应用内引导弹窗，「去开启」跳系统通知设置页 |

### 门禁（vivo V2548A / Android 15 真机）
`assembleDebug` PASS；`assembleRelease` PASS（R8 执行）；`testDebugUnitTest` PASS（含 widget 分组上限新断言）。真机走查：收藏→帖子→只看楼主空态→查看全部回复→5 楼预览卡（楼主/楼层 chip 完整、内联格式）→楼中楼 80% 弹层；S16 规则帖预览「抗压吧务团队1 [楼主] [4楼]」完整显示；通知权限系统弹窗→拒绝→应用内引导→跳转系统设置全链路 PASS。

### 标签规范统一 + 弹层顶部样式（2026-12-05 二轮）

- **规范定版**（全场景统一）：`用户名 [等级] [楼主|层主] [吧主|小吧主] [n楼]`；楼主/层主互斥（整帖楼主优先显示楼主，否则为所在楼层作者时显示层主），n 楼永远最后。覆盖四处：帖子头部 `UserNameText`、楼中楼列表、帖子内预览卡内联、收藏/跳转入口共用组件。
- **「层主」标签补齐**：`UserNameText` 新增 `isFloorOwner`；预览内联 `getContentText` 新增 `floorOwnerId`（楼中楼所在楼层作者，预览数据 `SubPostItemData.floorOwner`）；楼中楼列表从 `post` 取 `postAuthorId` 判定。真机验证：68 楼思哲先生在自己楼中楼回复，预览与列表均显示 `思哲先生 4 [层主] [1楼]`。
- **预览内联补吧务 chip**：`getContentText`/预览 inlineContent 按 [楼主|层主][吧务][n楼] 顺序渲染；真机验证 `抗压吧务团队1 [楼主] [小吧主] [4楼] : 回复…`。
- **弹层顶部两处样式**：`TitleCentredToolbar(insets = !isSheet)` 去掉 sheet 内的 status bar 空白（此前标题上方留一段白）；sheet 形态的楼层主体改紧凑头（`UserHeader` + 正文摘要 `content.plainText` 2 行 ellipsis + 点赞），不再渲染完整 `PostCard` 大白卡。真机验证：5 楼/68 楼弹层标题贴顶、楼层头一行化。

### 门禁
`assembleDebug` PASS；`assembleRelease` PASS（R8）；`testDebugUnitTest` PASS。真机（vivo V2548A）走查：S16 帖 2 楼头部 `[等级][楼主][小吧主]`、5 楼预览 `[楼主][小吧主][4楼]`、68 楼预览/列表 `[层主][n楼]`、50/68 楼弹层顶部紧凑无空白。

### 楼中楼样式对齐贴吧官方（2026-12-05 三轮，参照官方对照截图）

- **官方参照**：用户提供官方客户端「8楼的回复」弹层与 pb 楼层页对照截图。官方要点：列表项 = 头像 | 昵称(黑粗体)+等级徽章 … 右侧拇指点赞/踩/回复图标组，正文黑色，底部仅 `MM-dd` 灰日期；楼层头部身份标签（蓝描边「楼主」/红描边「小吧主」）紧跟昵称、等级殿后；时间行 `日期 IP属地` 无「来自」前缀；弹层顶部楼层主体紧凑卡。
- **落地改动**：
  - 标签样式改官方描边小圆角（`AuthorChip` 支持 `borderColor`，形状 4dp）：楼主蓝描边 `#1E88E5`、层主橙描边 `#ED6C00`、吧主/小吧主红描边 `#E53935`、n楼保持灰 pill；统一组件 `SubPostRoleChips`（core-ui public），顺序 `[楼主|层主] [吧务] [等级] [n楼]` 全场景一致。
  - 楼中楼列表项重构（`SubPostsPage.SubPostItem`）：弃用 `UserHeader+Card`，改官方三段式（名行含右侧 `AgreeThumb` 拇指点赞；正文复用 `contentRenders` 渲染；日期行）。
  - 弹层顶部楼层主体：同官方布局（名行+标签+拇指 / 完整正文 / 日期行），`insets=false` 消除 status bar 空白。
  - 时间行：`getDescText` 改 `MM-dd` + IP 属地；秒级时间戳补齐毫秒（此前直接 `Date(time)` 显示成 `01-22`）。
  - 楼层头部（`UserNameText`）顺序同步：`昵称 [楼主|层主] [吧务] [等级]`。
- **真机验证（vivo V2548A）**：5 楼弹层 `机车族科比 [层主(橙描边)] 11 [2楼] … 👍157 / 正文 / 12-04`；S16/水楼预览卡 `[楼主(蓝描边)] [小吧主?] [n楼]` 内联样式；弹层标题贴顶、主体卡紧凑。

### 门禁
`assembleDebug` PASS；`assembleRelease` PASS（R8）；`testDebugUnitTest` PASS。

### 楼中楼弹层两类视图与细节对齐（2026-12-05 四轮）

- **两类入口两类视图（对齐官方）**：点「查看全部 N 条回复」= 列表视图（楼层主体卡 + sticky「N 条楼中楼」统计头 + 列表）；点某一条楼中楼回复 = 「楼层消息」视图（楼层主体卡保持可见、目标回复定位到视口中部并带通栏高亮 `primary 12%`、无统计头）。入口 `loadFromSubPost = subPostId != 0L`，定位滚动 `scrollToItem(index, scrollOffset=-600)` 让目标条上方仍露出上一条内容。
- **「热门|最早」排序**：当前 `PbFloorRequestData` proto 无排序字段（仅 pbPage 有 `floor_sort_type`），盲补字段号无法保证生效，本轮不实现。
- **身份标签颜色纠正**：楼主/层主统一蓝色描边（官方单色，`#1E88E5`），不再多彩；吧主/小吧主保留红描边（对照官方首帖）；等级徽章按等级取色（蓝/黄等）与身份标签无关。
- **日期格式**：楼中楼时间行改 `MM-dd HH:mm`；秒级时间戳补齐毫秒（修复显示 `01-22`）。
- **统计头文案**：`%d 条回复` → `%d 条楼中楼`（对齐官方文案）。

### 门禁
`assembleDebug` PASS；`assembleRelease` PASS（R8）；`testDebugUnitTest` PASS。真机（vivo V2548A）验证：查看全部视图（主体卡+「9 条楼中楼」+列表）、单条定位视图（主体卡可见+目标条中部高亮）、层主蓝描边、日期带时间。

### 楼中楼页重设计（2026-12-05 五轮，参照官方截图 + ui-ux-pro-max 设计规则）

**设计规范**（三层色阶 + 8dp 节奏 + 跨页组件统一）：
- **色阶**：正文 `text`（黑）／元信息与前缀 `textSecondary`（灰）两档，消除全黑字无层次问题。
- **滚动结构**：LazyColumn = `[楼层主体卡, 统计头(非 sticky), 回复...]`。查看全部进入停统计头（楼层主体藏于上方，上翻露出、下翻统计头自然滚走）；点单条进入定位到目标回复视口中部。
- **统一点赞**：弹层弃用拇指 `AgreeThumb`，改用帖子页同款 `PostAgreeBtn` 心形胶囊（跨页语义统一，消除「乱飘」与图标不一致）。
- **统一 meta 行**：`DateTimeUtils.getRelativeTimeString · 来自属地`（`text_ip_location`），与帖子页楼层 meta 同构。
- **统计头**：`%d条楼中楼`（SemiBold）+ 底部 hairline；右侧 `热门｜最早` 文本式排序（复用帖子页正序倒序风格）。
- **热门排序**：服务端 pb/floor 无排序参数，仅单页数据（totalPage≤1）时提供客户端点赞降序；查看全部入口默认热门、点单条定位入口保持原序；多页隐藏 toggle。
- **回复前缀重排**：`withStyledReplyPrefix` 兼容 `appendText` 合并的单片结构与多片结构——「回复」灰粗体、人名灰且保留 user 注解（可点击）、冒号紧贴人名、正文黑色；`AnnotatedString.subSequence` 保留表情/链接富内容。
- **布局网格**：名行拆「内层 Row(weight=1f, 名字+chips 截断) + 固定点赞」修复点赞被挤出屏。

**门禁**：`assembleDebug` PASS；`testDebugUnitTest` PASS。真机（vivo V2548A）验证：楼层卡灰底带、统计头+排序（单页 9/24/38 条默认热门、多页 71 条隐藏 toggle）、上翻露楼层、下翻头滚走、心形点赞跨行右缘对齐、「回复 人名:」灰色前缀。

### 昵称样式统一（2026-12-05 六轮）

新增 `core-ui/ui/widgets/compose/PostNickname.kt` 作为帖子上下文昵称的唯一调整点：`PostNicknameText`（名行 Text）、`PostNicknameSpanStyle`（内联 SpanStyle）、`postNicknameColor`（非 Compose 上下文经 `colorTextSecondary` attr 取色）。规范 = 辅助灰（textSecondary）+ 常规字重。
- 覆盖：帖子页楼层名行（UserNameText）、楼中楼预览内联名（getContentText，弃 accent+Bold）、楼中楼弹层楼层主体/列表项名行、「回复 人名:」被回复人名。
- 「回复」二字恢复正文同款（黑、常规字重），不再置灰加粗。
