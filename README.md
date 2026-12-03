# <p align="center">Tieba Lite</p>

<p align="center">
    <a href="https://github.com/devpenn/TiebaLite/releases">
        <img alt="Release" src="https://img.shields.io/github/v/release/devpenn/TiebaLite?include_prereleases&style=flat">
    </a>
    <a href="https://github.com/devpenn/TiebaLite/actions/workflows/build.yml">
        <img alt="Build Status" src="https://github.com/devpenn/TiebaLite/actions/workflows/build.yml/badge.svg">
    </a>
    <img alt="Android" src="https://img.shields.io/badge/Android-7.0%2B-3DDC84?logo=android&logoColor=white&style=flat">
    <a href="LICENSE">
        <img alt="License" src="https://img.shields.io/github/license/devpenn/TiebaLite?style=flat">
    </a>
</p>

<p align="center">一个简洁、轻量的非官方百度贴吧 Android 客户端。</p>

## 特性

- **现代界面**：基于 Jetpack Compose 构建，支持自定义主题色、深色模式与多尺寸屏幕适配
- **完整浏览体验**：支持看吧、看帖、楼中楼、热议话题、全站搜索、图片缩放与视频播放
- **账号与辅助**：支持多账号切换、一键签到、内容屏蔽、浏览历史、帖子收藏与草稿保存
- **桌面小组件**：提供窄版与宽版贴吧话题榜小组件，支持状态驱动刷新与点击直达详情
- **应用内更新**：自动/手动检测 GitHub Releases 新版本，内置加速降级下载并直接唤起安装

## 下载安装

前往 [GitHub Releases](https://github.com/devpenn/TiebaLite/releases) 下载最新 APK 安装包（要求 Android 7.0 及以上）。

## 本地构建

环境要求：JDK 17、Android SDK（`compileSdk = 36`）。

```bash
git clone https://github.com/devpenn/TiebaLite.git
cd TiebaLite
./gradlew assembleRelease
```

项目架构约束、版本管理与发布流程详见 [AGENTS.md](AGENTS.md)。

## 致谢与友情链接

- 本项目基于 [HuanCheng65/TiebaLite](https://github.com/HuanCheng65/TiebaLite) 维护与演进
- [Starry-OvO/aiotieba: Asynchronous I/O Client for Baidu Tieba](https://github.com/Starry-OvO/aiotieba)
- [n0099/tbclient.protobuf: 百度贴吧客户端 Protocol Buffers 定义文件合集](https://github.com/n0099/tbclient.protobuf)

## 说明

- **本软件及源码仅供学习交流使用，严禁用于商业用途。**
- 本项目遵循 [GNU General Public License v3.0](LICENSE) 协议开源。
