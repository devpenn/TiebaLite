# 总控任务：App 初始化收敛（已完成）
## 完成状态
- 主体已在 `feature/arch-refactor` 完成，等编排者通知后随 P9 收口一起验收。
- `App.kt` 937 行 → 314 行，满足 ≤700 行目标。
- `AppInitializers.kt` 142 行 → 11 行启动绑定入口。
- `6782e1a0` 的 runtime 绑定抽取保持不变，并继续拆到 `initializer/` 分层文件。
## 落点
- `initializer/AppRuntimeState.kt`：`AppConfig`、`AppScreenInfo`
- `initializer/AppThemeDelegate.kt`：ThemeDelegate
- `initializer/CoreRuntimeBindings.kt`：network/display/image/io/proto runtime
- `initializer/FeatureRuntimeBindings.kt`：main/edit/misc/host runtime
- `initializer/AppBackgroundInitializer.kt`：崩溃取证、屏蔽库、表情库后台尾巴
- `initializer/AppActivityRegistry.kt`：前台 Activity 注册表
- `App.kt` 仅保留 Application 生命周期、线性启动顺序、资源字体缩放与 SketchFactory 实现
## 行为等价
- `App.onCreate` 调用顺序不变；后台线程、`runBlocking`、异常吞没、第三方 SDK 绑定顺序不变。
- runtime 绑定拆分前后所有赋值语句逐行比对一致。
- 公共 activity 管理方法保留在 `App`，内部改为委托注册表。
## 门
`clean assembleDebug assembleRelease testDebugUnitTest` PASS，5m21s；release R8 执行且资源收缩关闭。
