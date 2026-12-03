# <p align="center">Tieba Lite</p>
<p align="center">
    <a href="https://github.com/HuanCheng65/TiebaLite/actions/workflows/build.yml">
        <img alt="Build Status" src="https://github.com/HuanCheng65/TiebaLite/actions/workflows/build.yml/badge.svg?branch=4.0-dev">
    </a>
    <a href="https://t.me/tblite_discuss">
        <img alt="Status" src="https://img.shields.io/badge/-Telegram-blue?logo=telegram&style=flat">
    </a>
</p>

贴吧 Lite 是一个**非官方**的贴吧客户端。

## 说明

**本软件及源码仅供学习交流使用，严禁用于商业用途。**

## 友情链接

+ [Starry-OvO/aiotieba: Asynchronous I/O Client for Baidu Tieba](https://github.com/Starry-OvO/aiotieba)
+ [n0099/tbclient.protobuf: 百度贴吧客户端 Protocol Buffers 定义文件合集](https://github.com/n0099/tbclient.protobuf)
## 版本管理

### 版本号规范

采用语义化版本（SemVer 2.0.0）+ 预发布标识：

```
MAJOR.MINOR.PATCH[-阶段.构建序号]
  4.0.0            正式版（stable）
  4.0.0-alpha.1    内测版
  4.0.0-beta.4     公测版
  4.0.0-rc.1       候选发布版
```

| 段位 | 升级时机 | 兼容性 |
|---|---|---|
| MAJOR | 产品代际更替、架构不兼容变更 | 不保证兼容 |
| MINOR | 新功能、体验大版本优化 | 向下兼容 |
| PATCH | 缺陷修复、小优化 | 向下兼容 |

### 发布阶段生命周期

| 阶段 | 定位 | 版本名后缀 | 准入 / 准出 |
|---|---|---|---|
| alpha | 内测：功能开发中，接口与 UI 可能频繁变动 | `alpha.N` | 开发自测通过；发现缺陷直接修 |
| beta | 公测：功能完整，提前体验新功能，允许有已知问题 | `beta.N` | 功能开发完成；缺陷修复后 N 递增 |
| rc | 候选发布：**只修不增**，回归验证 | `rc.N` | 全量回归通过 → 转 stable |
| stable | 正式：面向全部用户 | 无后缀 | rc 回归全绿 |

阶段晋升方向：`alpha → beta → rc → stable`，不可跳级、不可回退（同一版本段内）。

### versionCode 编码规则

`versionCode = 1_000_000_000（纪元基准） + MAJOR×100_000_000 + MINOR×1_000_000 + PATCH×10_000 + build`

纪元基准 1_000_000_000 为 2026-12 版本体系重置点（旧版本历史上限约 4.2 亿），保证新体系下任意构建的 code 严格大于历史包。

| 版本 | versionCode |
|---|---|
| 1.0.0-beta.1 | 1100000001 |
| 1.0.0-rc.1 | 1100000002（build 连续递增，阶段只影响版本名） |
| 1.0.0 正式 | 1100000010（示例：该段第 10 次构建） |
| 1.1.0-beta.1 | 1110000001 |
| 2.0.0-beta.1 | 1200000001 |

规则：
- **单调递增**：任意一次构建的 code 必须大于此前所有构建，永不回退
- `build` 是该版本段内**连续递增的构建序号**（含预发布与正式），阶段切换不影响 code 序列
- 跨段升级（bump）后 build 归 0，重新从下一次出包递增

### 版本定义（单一来源）

所有版本信息只定义在根目录 **`version.properties`**（禁止散落在代码或 CI 脚本中）：

```properties
version.major=4      # MAJOR
version.minor=0      # MINOR
version.patch=0      # PATCH
version.phase=beta   # alpha / beta / rc；stable 留空
version.build=4      # 构建序号，每次出包自增 1
```

### 常用操作（Gradle task）

```bash
./gradlew versionNext            # 构建序号 +1 —— 每次出包前执行
./gradlew versionBump -Ptype=patch   # 升 PATCH（build 归 0），可选 major|minor|patch
./gradlew versionPhase -Pphase=rc    # 切换阶段（build 归 0），可选 alpha|beta|rc|stable
```

### 发布流程

1. **开发迭代期（alpha）**：`versionNext` → 出内测包自验；修复重出即 `versionNext` 递增
2. **功能冻结（转 beta）**：`versionPhase -Pphase=beta` → `versionNext` → 出公测包
3. **只修不增（转 rc）**：`versionPhase -Pphase=rc` → `versionNext` → 全量回归
4. **正式发布（转 stable）**：回归全绿后 `versionPhase -Pphase=stable` → `versionNext` → 出正式包 → 打 tag
5. **修复版本**：正式版发现缺陷 → `versionBump -Ptype=patch` → 回到 beta/rc 流程迭代

### Tag 规范

- 正式版：`v{MAJOR.MINOR.PATCH}`，如 `v4.0.0`
- 预发布：`v{MAJOR.MINOR.PATCH}-{阶段}.{构建序号}`，如 `v4.0.0-beta.4`
- tag 与包一一对应，正式 tag 指向该版本段最后一次构建的提交

### 约束

- 该体系下 `version.properties` 的每次变更必须随代码同 commit 提交，保证包与源码可追溯
- stable 发布后该版本段（同 MAJOR.MINOR.PATCH）不再出新包，缺陷走 PATCH 段迭代
