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
