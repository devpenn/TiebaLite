# Lane 任务：T3 DAO 读写测试

## 输入

- worktree：<由编排者创建后填入路径>；分支：feature/refactor-lane-t3
- 先读 `REFACTORING.md` 了解全局架构、红线与你的段落职责。

## 使命背景

改造目的：①影响面可控②增量构建③规则进构建配置④AI 协作友好⑤依赖统一⑥性能可证。后续抽 core-data 时，DAO 读写测试是保证用户数据和 Room schema 行为不变的第一道证据。

## 可写范围（清单外交只读）

- `app/src/test/java/com/huanchengfly/tieba/post/database/**`
- `lanes/LANE-T3-DAO.md` 内勾选或补充执行备注（不改动任务定义）

## 共享禁区（即使需要也不许改，记「待总控处理」）

`settings.gradle.kts`、`gradle/libs.versions.toml`、`build-logic/**`、`app/build.gradle.kts`、`:app` 生产源码与聚合文件。

## 任务

1. 用 Robolectric + Room in-memory database 测试 `AppDatabase`，不访问磁盘数据库。
2. 至少覆盖两个 DAO 的完整业务闭环：
   - `AccountDao`：insert、getById/getByUid、upsertByUid 首次插入、upsertByUid 更新、deleteByUid。
   - `HistoryDao` 或 `SearchHistoryDao`：插入、查询 Flow 首值、按业务键去重/替换、删除。
3. 对每个 DAO 断言返回的主键、业务键、字段值和列表顺序；不要只断言不抛异常。
4. 保持现有 schema version 41 与实体字段零变更；Room 自动生成 schema 不应有 diff。

## 执行纪律

- 单一变换：Robolectric 基础夹具与各 DAO 用例如需拆分，分别 commit；不夹带生产 DAO/实体重构。
- 动文件前 grep 引用面；不改表名、列名、主键、迁移和 schema JSON。
- 红线：Room schema JSON 内容零变更；release 配置、version.properties 不动。

## 完成标准

- `./gradlew :app:testDebugUnitTest --tests 'com.huanchengfly.tieba.post.database.*'` 全绿。
- `./gradlew assembleDebug`、`./gradlew assembleRelease`、`./gradlew testDebugUnitTest` 全绿。
- `git diff --exit-code -- app/schemas` 为空。
- 在 `REFACTORING.md` 追加唯一标题段落 `## Lane T3 报告`：动了什么/决策理由/自验结果/待总控处理事项。

## 完成动作

分支提交干净即报告完成。不合并、不 push、不碰主线。

## 执行备注（不改动任务定义）

- 2026-12-05 完成：新增 `AppDatabaseFixture`、`AccountDaoTest`（2 条）、`HistoryDaoTest`（1 条），全部使用 Robolectric + Room in-memory database。
- 断言覆盖生成/返回主键、业务键、完整实体字段、timestamp/count 排序与 `Flow.first()` 列表顺序；生产 DAO、实体、schema JSON 和构建配置零变更。
- 本 worktree 未提供 `local.properties`，验证通过命令级 `ANDROID_HOME=$HOME/Library/Android/sdk` 注入，未写入仓库文件。
