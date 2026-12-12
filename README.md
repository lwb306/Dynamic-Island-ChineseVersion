# 灵动岛中文版 · Android

[English](README.en.md) · [Русский](README.ru.md) · [中文版 Releases](https://github.com/lwb306/Dynamic-Island-ChineseVersion/releases)

灵动岛中文版 **1.7.4.6** 基于上游 Dynamic Island **1.7.4**，支持 **Android 8.0 及以上版本**。它在前置摄像头附近显示可交互的胶囊，用于控制音乐、回复通知、查看来电、导航和下载进度，也提供计时器、秒表、手电筒和天气。[上游项目](https://github.com/Arusaky/Dynamic-Island-)

## 中文版与原版的区别

| 项目 | 本仓库的独立中文版 | 上游原版 1.7.4 |
| --- | --- | --- |
| 界面语言 | 支持简体中文，覆盖首次设置、权限说明、设置页面和灵动岛卡片，保留上游已有语言 | 内置英语、俄语、印尼语、巴西葡萄牙语、哈萨克语、法语、西班牙语、土耳其语和乌克兰语 |
| Android 包名 | `io.github.lwb306.dynamicisland` | `com.akira.island` |
| 发布签名 | `lwb306` 的独立签名 | 上游维护者的发布签名 |
| 安装与设置 | 可与原版同时安装。首次打开需单独配置权限、位置和外观，后续更新同一中文版会保留其设置 | 使用原版自己的权限和设置，按上游发布渠道更新 |
| 应用内更新 | 从本仓库的 Releases 检查更新 | 从上游仓库的 Releases 检查更新 |

中文版沿用原版的核心功能、胶囊动画和设置结构。导航、通知回复和支付提示等功能取决于 Android 版本、设备系统以及相关应用提供的信息。

## 安装与首次设置

1. 从本仓库的 [Releases](https://github.com/lwb306/Dynamic-Island-ChineseVersion/releases) 获取已签名的 `DynamicIsland.apk`。如果页面还没有发布附件，可使用已有的中文版签名 APK，或按下文从源码构建调试版。
2. 打开应用，按首次设置的引导启用 **灵动岛中文版** 的无障碍服务，使胶囊可以显示在其他应用上方。若手机同时安装了两个版本，可只启用正在使用的无障碍服务，避免两个胶囊重叠。
3. 在 **首页 → 权限** 中按需开启通知访问，用于显示音乐、消息和下载进度。使用来电功能时，可按提示授予电话、通话记录和联系人权限。
4. 在 **外观 → 位置和大小** 中调节胶囊尺寸和偏移，使其对准前置摄像头。

语言默认为 **跟随系统**。可在 **功能 → 通用 → 语言 → 简体中文** 中手动切换。Android 系统设置里的应用名称、磁贴名称和无障碍说明随系统语言显示。

## 支持的活动

| 活动 | 使用方式 |
| --- | --- |
| 音乐 | 展开后查看封面和同步歌词，播放、暂停、切歌或拖动进度 |
| 通知和来电 | 阅读和回复受支持的消息、标为已读、接听或拒接来电 |
| 导航、打车和配送 | 查看转向、距离及预计到达时间，点按可打开来源应用 |
| 计时器、秒表和闹钟 | 查看剩余时间，使用暂停、重置等控件 |
| 下载、充电和支付 | 查看下载进度、充电状态和受支持应用的支付提示 |
| 空闲胶囊 | 查看时钟和电量，展开后使用天气、计时器、秒表或手电筒 |

点按或下滑可展开胶囊，上滑可收起。两个活动同时进行时，第二项活动可以显示为独立气泡。

要在灵动岛查看系统时钟的秒表或倒计时，请在 **功能 → 动态卡片** 开启 **计时器和秒表**。应用优先从系统时钟通知读取状态。关闭时钟通知时，可打开系统时钟并启动计时，灵动岛会尝试从当前界面识别；识别和控件可用性取决于时钟应用提供的信息。

应用也会识别符合条件的中文导航、打车和配送通知，并能解析中文的来电按钮、支付金额与结果、录音和录屏状态、热点连接设备数、传输速率和剩余时间。相关功能仍依赖通知访问权限及来源应用实际提供的信息。

要显示手机热点，请在 **功能 → 系统事件** 开启 **热点**。开启热点后，灵动岛会根据系统广播显示状态，连接设备数取自系统热点通知。若热点在服务启动前已开启，且系统未提供初始状态，可重新开关一次热点。

## 更新与源码构建

覆盖更新中文版时，安装包需要使用相同的包名和发布签名，版本号应高于已安装版本。应用会在安装前核验 APK 的包名、版本和签名。调试 APK 使用 Android 调试签名，适合开发和测试。

构建需要 **JDK 17** 和 **Android SDK 35**。在 Windows 的仓库根目录运行以下命令。

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```

macOS 或 Linux 使用 `./gradlew testDebugUnitTest assembleDebug`。调试 APK 位于 `app/build/outputs/apk/debug/app-debug.apk`。维护者可运行 `assembleRelease` 构建发布包，并使用中文版发布密钥签署。发布附件名为 `DynamicIsland.apk`，标签应与应用版本一致，例如 `v1.7.4.6`。

可使用 `apksigner verify --print-certs` 核对中文版发布证书的 SHA-256 指纹。

```text
484745c9a6167b084fb4675ae88cb5e2542058adeb460f9d4a632509f50420b0
```

界面译文维护在 [`zh.json`](app/src/main/assets/i18n/zh.json)，动态卡片和系统事件的文案维护在 [`settings_screens.xml`](app/src/main/res/values-zh/settings_screens.xml)。

## 致谢

原项目由 Arusaky 及其贡献者维护，使用 Kotlin、Jetpack Compose 和 Material 3。部分交互灵感来自 Dynamic Island for Windows，歌词来源之一为 LRCLIB。[原项目](https://github.com/Arusaky/Dynamic-Island-) · [Dynamic Island for Windows](https://github.com/mihailkotovski/DynamicIsland) · [LRCLIB](https://lrclib.net)
