# AGENTS.md

TiebaLite（非官方百度贴吧 Android 客户端）仓库的 Agent 工作指南。

## 项目概览

- **包名 / Application ID**：`com.huanchengfly.tieba.post`
- **模块结构**：单模块 Android 工程（`:app`）
- **仓库地址**：`https://github.com/devpenn/TiebaLite`（默认主分支 `main`）
- **核心入口**：`App`（`@HiltAndroidApp` + `SketchFactory`）、`MainActivityV2`（单 Activity Compose 宿主）

## 技术栈与构建环境

| 项目 | 配置 |
|---|---|
| 语言 / 工具链 | Kotlin `2.4.21`、Java/JVM `17`、KSP `2.3.14` |
| Android SDK | AGP `9.5.0`、`compileSdk = 36`、`targetSdk = 36`、`minSdk = 24`、`buildToolsVersion = "37.0.0"` |
| UI 框架 | Jetpack Compose（Material 2，BOM `2026.05.01`）、Compose Destinations（KSP 路由）、Glance AppWidget |
| 架构与存储 | MVI（`arch/BaseViewModel`）、Hilt、Room `2.8.5`（schema 位于 `app/schemas`）、DataStore Preferences、WorkManager |
| 网络与协议 | OkHttp `5`、Retrofit `3`、Square Wire `7`（`.proto` 定义位于 `app/src/main/protos`） |
| 媒体与图片 | Sketch `3`、ZoomImage、Media3 ExoPlayer |

### 依赖仓库与本地构建

- 依赖解析配置在 `settings.gradle.kts`：优先走阿里云 Maven 镜像与项目内置 `local-maven/`（提供 `com.github.stoyan-vuchev:system-ui-bars-tweaker`），再回退 JitPack / Huawei / Honor 仓库。
- `gradle.properties` 已开启并行构建与构建缓存、关闭守护进程（`org.gradle.daemon=false`）。
- 签名策略：根目录存在 `keystore.properties` 时使用 `config` 签名，否则回退 `debug` 签名。

常用构建命令：

```bash
./gradlew assembleDebug
./gradlew assembleRelease
./gradlew testDebugUnitTest
```

## 目录结构（`app/src/main/java/com/huanchengfly/tieba/post/`）

- `arch/`：MVI 基础设施（`BaseViewModel`、`BaseComposeActivity`、`UiState`、`UiIntent`、`PartialChange`、`UiEvent`、`GlobalEvent`）
- `api/`：贴吧 Web/App/Protobuf 接口定义、Retrofit/Wire 适配与拦截器、模型定义（`api/models/protos/`）
- `database/`：Room `AppDatabase`、`DatabaseModule` 及各 DAO（Account / Block / Draft / History / Search / TopForum）
- `repository/`：业务数据仓库层
- `ui/page/`：按业务域划分的 Compose 页面（`main`、`forum`、`thread`、`subposts`、`hottopic`、`search`、`user`、`settings`、`login`、`photoview`、`reply`、`webview` 等）
- `ui/common/`：主题系统（`theme/`）、偏好设置 DSL（`prefs/`）、动画与窗口尺寸适配
- `ui/widgets/`：可复用 Compose 组件（含 `compose/AppUpdaterHost.kt`）与自定义 View
- `widgets/`：Glance 桌面小组件（`HotTopicWidget.kt` 含窄版与宽版实现）
- `utils/`：工具类，含应用内更新（`AppUpdater.kt`）、崩溃导出（`CrashUtil.java`）、账号/主题/偏好工具
- `components/`、`services/`、`receivers/`：剪贴板识别、后台签到等系统组件

## 架构与实现约束

1. **MVI `uiState` 必须使用 `SharingStarted.Eagerly`**
   - `BaseViewModel._intentFlow` 是 `replay = 0` 的 `MutableSharedFlow`。
   - `uiState` 必须保持 `stateIn(viewModelScope, SharingStarted.Eagerly, initialState)`；使用 `WhileSubscribed` 会导致 ViewModel 初始化期间发送的意图在 UI 首次订阅前被丢弃。
2. **Release 构建禁止开启资源收缩**
   - `app/build.gradle.kts` 中 `buildTypes.release` 保持 `isMinifyEnabled = true` 与 `isShrinkResources = false`。
   - 动态主题通过 `resolveAttribute` 解析颜色属性，开启资源收缩会误删主题色资源导致运行时崩溃。
3. **Wire Protobuf 与 Compose 稳定性**
   - 协议定义放在 `app/src/main/protos`，生成类包路径 `com.huanchengfly.tieba.post.api.models.protos.**` 已配置在 `compose_stability_configuration.txt` 中，供 Compose 编译器判定稳定类型。
   - 新增或调整 proto 时保持既有生成包路径，避免破坏列表与详情页的重组跳过。
4. **桌面小组件（Glance）**
   - `HotTopicWidget`（窄版单列）与 `HotTopicWidgetWide`（宽版双列）继承自 `HotTopicWidgetBase`，配置位于 `res/xml/hot_topic_widget_info.xml` 与 `hot_topic_widget_wide_info.xml`。
   - 小组件数据与刷新状态通过 Glance DataStore `Preferences`（`WidgetState`）维护，点击刷新通过 `ActionCallback` 更新状态驱动重组。
5. **应用内更新通道**
   - `AppUpdater` 查询 `devpenn/TiebaLite` 的 GitHub Releases（取首个包含 `.apk` 资产的 Release，按 SemVer 与本地版本名比较），GitHub 直连失败时自动降级到公共反代镜像。
   - 更新弹窗与下载进度 UI 统一由全局 `AppUpdaterHost` 渲染，保持与应用主题一致。
6. **崩溃日志**
   - `CrashUtil` 捕获未处理异常并导出崩溃报告，排查运行期崩溃时优先核对导出日志与 `mapping.txt`。

## 版本管理与发布

### 单一来源

版本号统一定义在根目录 `version.properties`，由 `app/build.gradle.kts` 读取，禁止在业务代码或 CI 中硬编码版本：

```properties
version.major=1
version.minor=0
version.patch=0
version.phase=beta   # alpha / beta / rc；正式版留空
version.build=4      # 当前版本段内连续递增的构建序号
```

### 命名与 `versionCode` 规则

- **语义化版本（SemVer 2.0.0）**：
  - 正式版（`version.phase` 为空）：`{MAJOR}.{MINOR}.{PATCH}`（如 `1.0.0`）
  - 预发布版：`{MAJOR}.{MINOR}.{PATCH}-{phase}.{build}`（如 `1.0.0-beta.4`）
  - CI 构建自动附加 `+{7位SHA}` 元数据后缀
- **阶段生命周期**：`alpha → beta → rc → stable`（同版本段内单向晋升，不可跳级或回退；`rc` 阶段只修不增）。
- **`versionCode` 公式**：

  ```text
  versionCode = 1_000_000_000 + MAJOR * 100_000_000 + MINOR * 1_000_000 + PATCH * 10_000 + build
  ```

  `versionCode` 必须严格单调递增，永不回退；跨段升级（`versionBump`）后 `build` 归 0，同版本段切换阶段时需确保新包 `versionCode` 大于已发布构建（`versionPhase` 默认将 `version.build` 置 0，如需覆盖安装需同步保持 `build` 递增）。

### 版本操作命令

```bash
./gradlew versionNext                         # 构建序号 +1（每次出包前执行）
./gradlew versionBump -Ptype=patch            # 升级版本段（major|minor|patch），build 归 0
./gradlew versionPhase -Pphase=rc             # 切换阶段（alpha|beta|rc|stable），build 归 0
```

### Tag 与 CI 发布

- Tag 格式：`v{versionName}`（如 `v1.0.0-beta.4`、`v1.0.0`），`version.properties` 变更需随代码同 commit 提交。
- 推送 `v*` tag 自动触发 `.github/workflows/build.yml`：使用 JDK 17 构建 `assembleRelease`，并自动上传 Release APK 与 `mapping.txt` 到 GitHub Releases。
- `stable` 发布后同一 `MAJOR.MINOR.PATCH` 不再出新包，后续修复走 `PATCH` 递增。

## Git 与仓库卫生

- 切勿提交本地环境或构建产物文件：`local.properties`、`keystore.properties`、`apk/`、`*.jks`、`.zcode/` 等。
- 修改前先确认工作区所在分支与状态；存在并行分支任务时使用独立 `git worktree` 隔离改动。
