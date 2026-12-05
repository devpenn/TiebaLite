# Lane 任务：ForumPage 巨型文件拆解
## 输入
- worktree：<由编排者创建后填入路径>；分支：feature/refactor-lane-p9-forum-page
- 先读 REFACTORING.md、本文件与 `feature-forum/build.gradle.kts`
## 使命背景
改造目的：①影响面可控②增量构建③规则进构建配置④AI 协作友好⑤依赖统一⑥性能可证。Compose 拆分保持重组稳定性。
## 可写范围（清单外交只读）
- `feature-forum/src/main/java/com/huanchengfly/tieba/post/ui/page/forum/ForumPage.kt`
- 新增 `feature-forum/src/main/java/com/huanchengfly/tieba/post/ui/page/forum/**` 拆分文件
- `lanes/LANE-P9-FORUM-PAGE.md`
## 共享禁区（即使需要也不许改，记「待总控处理」）
`settings.gradle.kts`、`libs.versions.toml`、`build-logic/**`、`:app`、`:core-*`、其他 `feature-*`。
## 任务
1. 拆分 `ForumPage.kt`（约 1231 行）为页面骨架、头部、ThreadList、GeneralTabList、菜单/动作、状态组件等 200~400 行文件。
2. 保持 `ForumPage`、`ForumDetailPage`、`ForumRuleDetailPage`、`ForumSearchPostPage` 四个 @Destination 的签名/route/deep link/参数默认值不变。
3. 跨域导航继续 `RouteRuntime` / `FeatureRoutes`；禁止 import 其他 feature generated destination 或 `:app`。
4. Compose 参数保持稳定；不改刷新、排序、筛选、签到、关注等交互和协议参数。
## 执行纪律
纯移动与拆分分别 commit；R100/`diff --find-renames -w` 审计；红线 Eagerly/release/proto/schema/version 不动。
## 完成标准
三道门全绿；`ForumPage.kt` 不超过 500 行；REFACTORING.md 追加拆分映射与自验结果。
## 完成动作
分支提交干净即报告完成。不合并、不 push、不碰主线。
