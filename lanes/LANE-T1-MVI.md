# Lane 任务：T1 MVI 流转测试

## 输入

- worktree：<由编排者创建后填入路径>；分支：feature/refactor-lane-t1
- 先读 `REFACTORING.md` 了解全局架构、红线与你的段落职责。

## 使命背景

改造目的：①影响面可控②增量构建③规则进构建配置④AI 协作友好⑤依赖统一⑥性能可证。测试是后续搬移的回归锚点；遇取舍优先选择能约束 MVI 生命周期语义的方案，并在 lane 段落记录理由。

## 可写范围（清单外交只读）

- `app/src/test/java/com/huanchengfly/tieba/post/arch/**`
- `lanes/LANE-T1-MVI.md` 内勾选或补充执行备注（不改动任务定义）

## 共享禁区（即使需要也不许改，记「待总控处理」）

`settings.gradle.kts`、`gradle/libs.versions.toml`、`build-logic/**`、`app/build.gradle.kts`、`:app` 生产源码与聚合文件。

## 任务

1. 为 `arch/BaseViewModel` 建立可复用的纯 JVM 测试夹具，不修改生产类。
2. 覆盖以下 MVI 流转：
   - ViewModel 构造期发出的 Init intent 必须被 `SharingStarted.Eagerly` 保留，测试不得先订阅再发。
   - Intent → PartialChange → reduce → State 的基础路径。
   - 相同 state 去重；不同 state 正常更新。
   - `dispatchEvent` 返回非空事件时能通过 `uiEventFlow` 观察到；返回 null 不发射。
3. 用 `kotlinx-coroutines-test` 控制 `viewModelScope`，验证 `_intentFlow` replay=0 语义不因测试被弱化。
4. 断言必须到业务结果，不能只断言 flow 非 null 或协程完成。

## 执行纪律

- 单一变换：测试夹具与用例如需拆分，分别 commit；本 lane 不做生产源码移动或拆分。
- 动文件前 grep 引用面；不改 `BaseViewModel` 可见性、行为或签名。
- 红线：`uiState` 保持 `stateIn(viewModelScope, SharingStarted.Eagerly, initialState)`；禁止 `WhileSubscribed`。
- 不改 release 配置、proto、Room schema、version.properties、签名与更新逻辑。

## 完成标准

- `./gradlew :app:testDebugUnitTest --tests 'com.huanchengfly.tieba.post.arch.*'` 全绿。
- `./gradlew assembleDebug`、`./gradlew assembleRelease`、`./gradlew testDebugUnitTest` 全绿。
- `grep -RnE 'SharingStarted\\.(Eagerly|WhileSubscribed)' app/src/main/java` 结果符合 Eagerly 红线。
- 在 `REFACTORING.md` 追加唯一标题段落 `## Lane T1 报告`：动了什么/决策理由/自验结果/待总控处理事项。

## 完成动作

分支提交干净即报告完成。不合并、不 push、不碰主线。
