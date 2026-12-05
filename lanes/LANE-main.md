# Lane 任务：main
## 输入
- worktree：<由编排者创建后填入路径>；分支：feature/refactor-lane-m1
- 先读 REFACTORING.md 了解全局架构、红线与你的段落职责
## 使命背景
改造目的：①影响面可控②增量构建③规则进构建配置④AI 协作友好⑤依赖统一⑥性能可证。遇取舍选更能兑现上述目的的方案并记录理由。
## 可写范围（清单外交只读）
- app/src/main/java/com/huanchengfly/tieba/post/ui/page/main/**
- feature-main/**（含 feature-main/build.gradle.kts）
- lanes/LANE-main.md
## 共享禁区（即使需要也不许改，记「待总控处理」）
settings.gradle.kts、libs.versions.toml、build-logic/**、:app 聚合文件、core-*/**、feature-settings/**、其他 feature-*/**
## 任务
1. 将上列 `ui/page/main/**` 18 个 Kotlin 文件 `git mv` 到 `feature-main/src/main/java` 同包路径；不改类名、包名、行为。
2. 把 3 个 `@Destination`（MainPage/ExplorePage/HotPage）随文件迁入 `:feature-main`；feature KSP 用 `compose-destinations.mode=destinations` 与 `moduleName=featureMain`。
3. R 引用优先切 `core-ui R`；main 专属资源迁 `feature-main/src/main/res`，禁止复制改名。
4. 平台能力只能消费已下沉 core API；确需 `:app` 专属能力时先建 feature 内接口并记录「待总控绑定」，禁止 import `:app`。
## 执行纪律
单一变换（纯移动与拆分分别 commit）；git mv 保留历史；diff --find-renames -w 审计；动文件前 grep 引用面；红线：Eagerly / shrinkResources=false / proto 包路径 / Room schema 内容 / version.properties 不动；Compose 拆分保重组稳定性。
## 完成标准
`./gradlew assembleDebug + assembleRelease + testDebugUnitTest` 全绿；REFACTORING.md 追加段落（动了什么/决策理由/自验结果/待总控处理事项）。
## 完成动作
分支提交干净即报告完成。不合并、不 push、不碰主线。
