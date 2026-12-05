# Lane 任务：forum
## 输入
- worktree：<由编排者创建后填入路径>；分支：feature/refactor-lane-f1
- 先读 REFACTORING.md 了解全局架构、红线与你的段落职责
## 使命背景
改造目的：①影响面可控②增量构建③规则进构建配置④AI 协作友好⑤依赖统一⑥性能可证。遇取舍选更能兑现上述目的的方案并记录理由。
## 可写范围（清单外交只读）
- app/src/main/java/com/huanchengfly/tieba/post/ui/page/forum/**
- feature-forum/**（含 feature-forum/build.gradle.kts）
- lanes/LANE-forum.md
## 共享禁区（即使需要也不许改，记「待总控处理」）
settings.gradle.kts、libs.versions.toml、build-logic/**、:app 聚合文件、core-*/**、feature-settings/**、其他 feature-*/**
## 任务
1. 将 forum 12 个 Kotlin 文件 `git mv` 到 `feature-forum/src/main/java` 同包路径；不改类名、包名、协议参数与交互。
2. 4 个 `@Destination`（ForumPage/ForumDetailPage/ForumRuleDetailPage/ForumSearchPostPage）随迁；feature KSP `mode=destinations`、`moduleName=featureForum`。
3. forum 专属资源随迁；通用资源切 `core-ui R`；不得重复资源名造成语义漂移。
4. app 专属平台能力禁止 import；如必须，先建 feature 内接口并记录「待总控绑定」。
## 执行纪律
单一变换（纯移动与拆分分别 commit）；git mv 保留历史；diff --find-renames -w 审计；动文件前 grep 引用面；红线：Eagerly / shrinkResources=false / proto 包路径 / Room schema 内容 / version.properties 不动；Compose 拆分保重组稳定性。
## 完成标准
三道门全绿；REFACTORING.md 追加段落（动了什么/决策理由/自验结果/待总控处理事项）。
## 完成动作
分支提交干净即报告完成。不合并、不 push、不碰主线。
