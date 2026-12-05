# Lane 任务：user
## 输入
- worktree：<由编排者创建后填入路径>；分支：feature/refactor-lane-u1
- 先读 REFACTORING.md、本文件与 `feature-user/build.gradle.kts`
## 可写范围
- `app/src/main/java/com/huanchengfly/tieba/post/ui/page/user/**`
- `feature-user/**`
- `lanes/LANE-user.md`
## 共享禁区
同 main lane。
## 基座已预接线
feature-user 已接 core 与 Destinations KSP `featureUser`；空导出列表在 `com.huanchengfly.tieba.post.feature.user.navigation`；`:app` 已聚合。
## 基座 v2 新增
- Prefs DSL/TextPref、PhotoViewData/PicItem、TiebaApi facade、ImageRuntime、Permission/Photo 宿主 bridge、BlockManager 已落地。
- feature-user 依赖已补齐 Compose/Material/icons、Lottie、ConstraintLayout、SystemUIBarsTweaker、Sketch。
- user 资源已预复制 51 strings、2 drawables、2 raw。u1 保留成果已 rebase；继续迁移时切 `FeatureUserR.*` 并删除 app 重复资源。
- EditProfileActivity 依赖 PhotoPathRuntime/CoreIoRuntime/ImageRuntime 绑定，无需 import :app。

## 任务
0. 宿主动作不得 import `:app`：复制/分享/举报/签到改 `HostActionRuntime.copy/share/report/sign`。
1. 10 个 user 文件迁移，含 `EditProfileActivity`；manifest 注册不改。
2. 2 个目的地精确迁移：`UserProfilePage`、`FollowListPage`。
3. 填充 `FeatureUserDestinations`；跨域只用路由契约。
4. user 专属资源随迁；权限请求若依赖 app 弹窗，建接口记录「待总控绑定」。
## 纪律 / 完成标准
通用纪律；三道门全绿；报告追加；不合并不 push。

## u1 执行状态（2026-12-05）
- 已完成契约适配、双目的地导出、FeatureRoutes 跨域跳转与资源去重；三道门全绿。
- 待总控：删除 app 旧包路径 `UserDestinationCompatibility.kt`，并在宿主绑定 `EditProfileHostRuntime`。
