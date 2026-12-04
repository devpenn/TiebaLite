# Lane 任务：T2 API 模型映射测试

## 输入

- worktree：<由编排者创建后填入路径>；分支：feature/refactor-lane-t2
- 先读 `REFACTORING.md` 了解全局架构、红线与你的段落职责。

## 使命背景

改造目的：①影响面可控②增量构建③规则进构建配置④AI 协作友好⑤依赖统一⑥性能可证。后续会抽 proto/network/api，模型映射测试是防止协议行为漂移的硬证据。

## 可写范围（清单外交只读）

- `app/src/test/java/com/huanchengfly/tieba/post/api/**`
- `lanes/LANE-T2-API.md` 内勾选或补充执行备注（不改动任务定义）

## 共享禁区（即使需要也不许改，记「待总控处理」）

`settings.gradle.kts`、`gradle/libs.versions.toml`、`build-logic/**`、`app/build.gradle.kts`、`:app` 生产源码与聚合文件。

## 任务

1. 建立不发起真实网络的 API 模型映射测试；禁止访问真实百度接口。
2. 至少覆盖三类代表性映射：
   - Protobuf：选择一个核心响应（建议 `PbPageResponse` 或 `FrsPageResponse`）做 Wire encode/decode round-trip，验证关键字段与嵌套字段。
   - JSON/Web：选择一个 Retrofit JSON bean 与一个 web bean，验证解析后的关键业务字段、默认值或可空语义。
   - 结果包装：验证 `ApiResult` 成功/失败承载不吞异常、不静默改值。
3. 每条测试先写最小 fixture 字面量，禁止依赖外部文件或网络环境。
4. 如果发现生产模型明显不可测且必须重构，不改动；在报告记「待总控处理」。

## 执行纪律

- 单一变换：fixture 与测试分层如需拆分，分别 commit；不夹带生产代码重构。
- 动文件前 grep 引用面；不改协议字段、Wire proto、请求参数和接口签名。
- 红线：proto 文件内容与生成包路径零变更；release 配置、version.properties 不动。

## 完成标准

- `./gradlew :app:testDebugUnitTest --tests 'com.huanchengfly.tieba.post.api.*'` 全绿。
- `./gradlew assembleDebug`、`./gradlew assembleRelease`、`./gradlew testDebugUnitTest` 全绿。
- `git diff --exit-code -- app/src/main/protos app/schemas` 为空。
- 在 `REFACTORING.md` 追加唯一标题段落 `## Lane T2 报告`：动了什么/决策理由/自验结果/待总控处理事项。

## 完成动作

分支提交干净即报告完成。不合并、不 push、不碰主线。

## 执行备注

- 2026-12-05：已新增 `app/src/test/java/com/huanchengfly/tieba/post/api/ApiModelMappingTest.kt`，全部 fixture 为测试内字面量，未访问网络、未改外部文件、未改共享构建配置与生产源码。
