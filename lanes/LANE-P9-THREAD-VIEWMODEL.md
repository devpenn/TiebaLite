# Lane 任务：ThreadViewModel 巨型文件拆解
## 输入
- worktree：<由编排者创建后填入路径>；分支：feature/refactor-lane-p9-thread-viewmodel
- 先读 REFACTORING.md、本文件与 `feature-thread/build.gradle.kts`
## 当前事实
- `ThreadViewModel.kt` 当前 1325 行；`SubPostItemData` 已迁至 `core-ui.ui.models`。
- 与 `LANE-P9-THREAD-PAGE.md` 同属 feature-thread，必须串行或合并为同 lane 执行；禁止两个 worktree 同时改 `ThreadPage.kt` / `ThreadViewModel.kt` 所在域。
## 使命背景
改造目的：①影响面可控②增量构建③规则进构建配置④AI 协作友好⑤依赖统一⑥性能可证。MVI 意图流是动刀路径，测试只补关键流。
## 可写范围（清单外交只读）
- `feature-thread/src/main/java/com/huanchengfly/tieba/post/ui/page/thread/ThreadViewModel.kt`
- 新增 `feature-thread/src/main/java/com/huanchengfly/tieba/post/ui/page/thread/**` ViewModel/Intent/PartialChange/Reducer 文件
- `feature-thread/src/test/java/**` 仅可新增/调整 ThreadViewModel 关键流转测试
- `lanes/LANE-P9-THREAD-VIEWMODEL.md`
## 共享禁区（即使需要也不许改，记「待总控处理」）
`settings.gradle.kts`、`libs.versions.toml`、`build-logic/**`、`:app`、`:core-*`、其他 `feature-*`。
## 任务
1. 拆分 `ThreadViewModel.kt`（约 1325 行）为 Intent、PartialChange、Reducer、状态映射、副作用处理等 200~400 行文件。
2. `uiState` 保持 `stateIn(viewModelScope, SharingStarted.Eagerly, initialState)`；禁止 WhileSubscribed。
3. 不改业务分支、协议参数、错误文案、重试/加载语义；MVI reduce 顺序保持等价。
4. 为核心 Init/Load/Agree/Delete/Reply 流补 5~8 条关键单测，不追求全量覆盖。
## 执行纪律
结构拆分独立 commit；测试独立 commit；`diff --find-renames -w` 审计；红线 Eagerly/release/proto/schema/version 不动。
## 完成标准
三道门全绿；`ThreadViewModel.kt` 不超过 500 行；新增测试通过；REFACTORING.md 追加拆分映射与测试结果。
## 完成动作
分支提交干净即报告完成。不合并、不 push、不碰主线。

## P9 执行记录（2026-12-05）

- 实际分支：`feature/refactor-lane-p9-thread`（PAGE 后串行执行）。
- `ThreadViewModel.kt`：1325 行 → 497 行（达标 ≤500）。
- `uiState` 仍为 `stateIn(viewModelScope, SharingStarted.Eagerly, initialState)`；PartialChange 顺序与分支逻辑未改。

### 拆解映射

| 原 ThreadViewModel 内容 | 新文件 / 符号 |
|---|---|
| UiIntent 全量契约 | `ThreadUiIntent.kt` |
| `ThreadPartialChange` 标记接口 | `ThreadPartialChange.kt` |
| Init / Load / LoadFirstPage / LoadMore / LoadPrevious / LoadLatestPosts / LoadMyLatestReply | `ThreadPartialChangesLoading.kt` |
| ToggleImmersiveMode / Favorite / Agree / Poll / Delete | `ThreadPartialChangesActions.kt` |
| UiState / UiEvent / ThreadSortType / PostItemData | `ThreadUiState.kt` |
| `removeAt`、`Post.subPosts`、`getNextPagePostId` | `ThreadViewModelHelpers.kt` |
| ViewModel / PartialChangeProducer / dispatchEvent | `ThreadViewModel.kt` |

### 关键测试

新增 `ThreadViewModelReducerTest`：8 条，覆盖 Init 成功/失败、Load start、Thread Agree start/success、Post Agree success、DeletePost 成功、DeleteThread 失败。测试断言以现有 reducer 行为为准（失败分支保持原 `isRefreshing`、agree delta 由 proto 扩展计算）。

### 门禁

| 门 | 结果 |
|---|---|
| `./gradlew assembleDebug` | PASS（31s） |
| `./gradlew assembleRelease` | PASS（2m10s，R8 执行） |
| `./gradlew testDebugUnitTest` | PASS（16s；全仓聚合门） |
| MVI grep | feature-thread 无 `WhileSubscribed` |
| proto / Room schema / `version.properties` | 本轮无 diff |

### 真机回归修复（2026-12-05）

- 恢复拆分时误删的 `ThreadViewModel` `@Stable` / `@HiltViewModel`。
- 新增 Load 成功/失败 reducer 断言；`PbPageRepository.pbPage` 与 Load 参数协议链路无 diff。
- feature-thread 测试 10/10 PASS；三道门复验全绿，修复 commit：`2a450734`。
