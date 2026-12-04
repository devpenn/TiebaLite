# Lane 任务：A API 纯模型基础

## 输入

- worktree：<由编排者创建后填入路径>；分支：feature/refactor-lane-a
- 先读 `REFACTORING.md` 了解 P5/P6 前置准备、红线与调整后的 lane 范围。

## 使命背景

改造目的：①影响面可控②增量构建③规则进构建配置④AI 协作友好⑤依赖统一⑥性能可证。本 lane 是 API 层第一阶段，只搬稳定且不会触发跨模块 Kotlin smart-cast 语义变化的纯模型。

## 可写范围（清单外交只读）

- `core-api/src/main/**`
- 以下源文件从 `app/src/main/java/com/huanchengfly/tieba/post/api/models/**` 纯 `git mv` 到同包路径：
  - 仅限：无 `android.*` / `androidx.compose.runtime` / `com.huanchengfly.tieba.post.App` import；
  - Kotlin 文件必须全文件无 `var` 属性；
  - Java 文件不得 import `App` 或 `utils.FileUtil`；
  - 排除 `protos/**`；
  - 可移动候选包括 `AddPostBean.kt`, `AgreeBean.kt`, `ChangelogBean.kt`, `CollectDataBean.kt`, `CommonResponse.kt`, `FollowBean.kt`, `GetForumListBean.kt`, `GetUserBlackInfoBean.kt`, `InitNickNameBean.kt`, `LoginBean.kt`, `MSignBean.kt`, `MessageListBean.kt`, `MsgBean.kt`, `NewCollectDataBean.kt`, `NewUpdateBean.kt`, `PicPageBean.kt`, `PicToIdJsonBean.kt`, `SearchPostBean.kt`, `SignResultBean.kt`, `SofireResponse.kt`, `SubFloorListBean.kt`, `Sync.kt`, `ThreadStoreBean.kt`, `TopicDetailBean.kt`, `UpdateInfoBean.kt`, `UploadPictureResultBean.kt`, `web/ForumHome.kt`, `web/Profile.kt`, `web/WebBase.kt`，以及符合同样规则的 `UploadResultBean.java`, `WebReplyResultBean.java`, `WebUploadPicBean.java`, `web/ForumBean.java`, `web/HotMessageListBean.java`, `web/HotTopicBean.java`, `web/HotTopicForumBean.java`, `web/HotTopicMainBean.java`, `web/HotTopicThreadBean.java`。
- `lanes/LANE-A.md` 执行备注；`REFACTORING.md` 追加 Lane A 报告。

## 共享禁区（即使需要也不许改，记「待总控处理」）

`settings.gradle.kts`、`gradle/libs.versions.toml`、`build-logic/**`、所有模块 `build.gradle.kts`、`:app` 聚合文件、`app/src/main/protos/**`、Retrofit/API interface/impl、interceptors。

## 任务

1. 只按白名单做 `git mv`；保留原 Java/Kotlin package，不改类名、字段、序列化注解、继承关系。
2. 不迁移 proto、网络接口、拦截器、`ITiebaApi`、`MixedTiebaApiImpl`。proto 物理抽取已因跨模块 `var/public API` smart-cast 语义推迟到 API 域治理后；本 lane 只做 API 纯模型基础。
3. 移动后运行编译；若出现非移动引入的编译错误，停止并记录，不得改生产行为。
4. 对移动清单执行 `git diff --find-renames -w` 审计，确认内容 100% 不变。

## 执行纪律

- 单一变换：只做纯移动，不夹带访问器、DTO 改造或业务修复。
- 红线：协议字段/参数/文案不变；proto 与 schema 不动；Eagerly 与 release 配置不动；version.properties 不动。
- 不改测试来迁就被移动模型；现有 API 模型测试应原样通过。

## 完成标准

- `./gradlew assembleDebug`、`./gradlew assembleRelease`、`./gradlew testDebugUnitTest` 全绿。
- `git diff --find-renames -w` 显示移动文件内容零变更。
- `grep -RnE '^import (android\.|androidx\.compose\.runtime|com\.huanchengfly\.tieba\.post\.App)' core-api/src/main` 无结果；Java/Kotlin 包路径保持原值。
- `REFACTORING.md` 追加 `## Lane A 报告`：动了什么/决策理由/自验结果/待总控处理事项。

## 完成动作

分支提交干净即报告完成。不合并、不 push、不碰主线。

## 执行备注

执行日期：2026-12-05。

1. 本轮实际移动 30 个白名单内模型文件，全部为 `git mv`，原 Java/Kotlin package、类名、字段、注解与继承关系保持不变。
2. 初筛和 `:core-api` 编译验证后，8 个候选暂缓：`CommonResponse.kt`、`MessageListBean.kt`、`PicPageBean.kt` 依赖仍在 `:app` 的 `api/adapters`；`GetUserBlackInfoBean.kt` 依赖 `PermissionListBean`；`SubFloorListBean.kt` 依赖 `ThreadContentBean`；`ThreadStoreBean.kt` 的 `javax.annotation.concurrent.Immutable` 不在当前 `:core-api` classpath；`web/ForumBean.java` 依赖 `api/adapters` 与 `ForumPageBean`；`SignResultBean.kt` 会触发消费侧跨模块 public API smart cast 编译失败。
3. 未移动 proto、网络接口、实现、拦截器、adapter、消费方，也未改共享构建文件、测试、proto/schema 和 `version.properties`。
