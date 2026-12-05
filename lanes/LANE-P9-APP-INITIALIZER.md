# 总控任务：App 初始化收敛（剩余工作）
## 输入
- 分支：`feature/arch-refactor`；总控亲自执行，不派 lane、不建 worktree。
- 先读 `REFACTORING.md`、`App.kt`、`AppInitializers.kt`。
## 已完成基线
- `6782e1a0` 已把跨模块 runtime 绑定抽到 `Context.bindAppRuntime()`；该步不可回退。
- 当前事实：`App.kt` 937 行，`AppInitializers.kt` 142 行；`App.kt` 仍内联 `Config`、`ScreenInfo`、`ThemeDelegate` 与 activity 生命周期管理。
## 可写范围（清单外交只读）
- `app/src/main/java/com/huanchengfly/tieba/post/App.kt`
- `app/src/main/java/com/huanchengfly/tieba/post/AppInitializers.kt`
- 新增 `app/src/main/java/com/huanchengfly/tieba/post/initializer/**`
- `app/src/main/java/com/huanchengfly/tieba/post/MainActivityV2.kt` 仅允许 runtime 绑定迁移所需最小编译适配
- `lanes/LANE-P9-APP-INITIALIZER.md`
## 共享禁区（即使需要也不许改，记「待总控处理」）
`settings.gradle.kts`、`libs.versions.toml`、`build-logic/**`、业务 feature/core 模块、manifest。
## 剩余任务
1. 把 `Config`、`ScreenInfo`、`ThemeDelegate`、activity 管理、崩溃/DataStore/签到/后台线程初始化归类到明确的启动编排对象或 Initializer。
2. `App.onCreate` 保留线性启动顺序；保持线程、runBlocking、异常吞没和第三方 SDK 语义完全一致。
3. `App.kt` 目标不超过 700 行；`AppInitializers.kt` 若继续增长，按 network/theme/image/host/business 分文件，但不引入 AndroidX App Startup，除非零行为差异并记录理由。
4. 不改 version.properties、签名、AppUpdater 版本比较、协议参数与文案。
## 执行纪律
每类初始化收敛独立 commit；`git diff --find-renames -w` 审计；红线 Eagerly/release/proto/schema/version 不动。
## 完成标准
三道门全绿；冷启动行为无变化；`App.kt` 不超过 700 行；总控在 `REFACTORING.md` 记录初始化顺序表并标记本任务完成。
