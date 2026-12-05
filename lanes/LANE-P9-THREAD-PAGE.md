# Lane 任务：ThreadPage 巨型文件拆解
## 输入
- worktree：<由编排者创建后填入路径>；分支：feature/refactor-lane-p9-thread-page
- 先读 REFACTORING.md、本文件与 `feature-thread/build.gradle.kts`
## 当前事实
- `MiscPostCard` 已在接续总控 commit `60f9fa54` 删除，SubPosts 已消费 `core-ui.ThreadPostCard`；本 lane 不再改 feature-misc，不得重建重复卡片。
- `ThreadPage.kt` 当前 2181 行。
## 使命背景
改造目的：①影响面可控②增量构建③规则进构建配置④AI 协作友好⑤依赖统一⑥性能可证。遇取舍优先“影响面可控 + AI 协作友好”，理由写进 REFACTORING.md。
## 可写范围（清单外交只读）
- `feature-thread/src/main/java/com/huanchengfly/tieba/post/ui/page/thread/ThreadPage.kt`
- 新增 `feature-thread/src/main/java/com/huanchengfly/tieba/post/ui/page/thread/**` 拆分文件
- `lanes/LANE-P9-THREAD-PAGE.md`
## 共享禁区（即使需要也不许改，记「待总控处理」）
`settings.gradle.kts`、`libs.versions.toml`、`build-logic/**`、`:app`、`:core-*`、其他 `feature-*` 构建与业务文件。
## 任务
1. 拆分 `ThreadPage.kt`（约 2181 行）为 200~400 行文件：页面骨架、TopBar、BottomBar、PostCard/SubPostCard、ThreadMenu、状态/占位组件、协议详情卡片等。
2. 保持包路径 `com.huanchengfly.tieba.post.ui.page.thread`；`ThreadPage` @Destination 签名、参数、deep link、route、默认值零变更。
3. 继续复用 `core-ui.ThreadPostCard` / `SubPostItemData`；不得从 feature-thread 依赖 feature-misc，也不得把 UI 拆分件复制回 feature。
4. 跨域动作继续走 `RouteRuntime` / `HostActionRuntime`；同域 generated destination 可直接用。
5. Compose 拆分必须保持重组稳定性：参数尽量 immutable、lambda 不在重组内反复创建、避免无意识 `Modifier` 重建。
## 执行纪律
纯移动与结构拆分分别 commit；`git mv`/`git diff --find-renames -w` 审计；动文件前 grep 引用面；红线 Eagerly/release/proto/schema/version 不动；不改协议参数、文案、交互。
## 完成标准
`./gradlew assembleDebug`、`assembleRelease`、`testDebugUnitTest` 全绿；`ThreadPage.kt` 不超过 600 行；无 `MiscPostCard` 重复；REFACTORING.md 追加段落与拆分映射表。
## 完成动作
分支提交干净即报告完成。不合并、不 push、不碰主线。
