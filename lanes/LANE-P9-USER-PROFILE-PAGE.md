# Lane 任务：UserProfilePage 巨型文件拆解
## 输入
- worktree：<由编排者创建后填入路径>；分支：feature/refactor-lane-p9-user-profile-page
- 先读 REFACTORING.md、本文件与 `feature-user/build.gradle.kts`
## 使命背景
改造目的：①影响面可控②增量构建③规则进构建配置④AI 协作友好⑤依赖统一⑥性能可证。Compose 拆分优先 AI 定位准确。
## 可写范围（清单外交只读）
- `feature-user/src/main/java/com/huanchengfly/tieba/post/ui/page/user/UserProfilePage.kt`
- 新增 `feature-user/src/main/java/com/huanchengfly/tieba/post/ui/page/user/**` 拆分文件
- `lanes/LANE-P9-USER-PROFILE-PAGE.md`
## 共享禁区（即使需要也不许改，记「待总控处理」）
`settings.gradle.kts`、`libs.versions.toml`、`build-logic/**`、`:app`、`:core-*`、其他 `feature-*`。
## 任务
1. 拆分 `UserProfilePage.kt`（约 1194 行）为页面骨架、资料头、Tab 内容、关注/粉丝列表、拉黑权限弹窗、编辑入口等 200~400 行文件。
2. `UserProfilePage`、`FollowListPage` generated destination 签名/route/deep link/参数不变。
3. `EditProfileActivity` 与 host runtime 调用不改；跨域仍走 RouteRuntime/FeatureRoutes。
4. 不改登录态判断、关注/拉黑交互、文案与协议参数。
## 执行纪律
纯移动与拆分分别 commit；R100/`diff --find-renames -w` 审计；红线 Eagerly/release/proto/schema/version 不动。
## 完成标准
三道门全绿；`UserProfilePage.kt` 不超过 500 行；REFACTORING.md 追加拆分映射与自验结果。
## 完成动作
分支提交干净即报告完成。不合并、不 push、不碰主线。

## 执行报告（2026-12-05）

- 实际分支：`feature/refactor-lane-p9-user`（编排者给定 worktree 分支）。
- `UserProfilePage.kt`：1194 → 277 行。
- 拆分文件：`UserProfileDialogs.kt`（151）、`UserProfileDetail.kt`（304）、`UserProfileContentNormal.kt`（282）、`UserProfileContentExpanded.kt`（180）、`UserProfileToolbar.kt`（168）、`UserProfileTabs.kt`（89）。
- 12 个迁移 symbol 原块归一化 diff 为空；仅文件内私有符号改模块内 `internal`。
- 三道门全绿：assembleDebug PASS；`:feature-user:clean assembleRelease --no-build-cache` PASS（R8 / minify=true / shrinkResources=false）；testDebugUnitTest PASS（16/0/0/0）。
- 红线审计零 diff：proto、schema、`version.properties`、共享禁区；MVI Eagerly 保持。
- 状态：完成，分支干净；不合并、不 push。
