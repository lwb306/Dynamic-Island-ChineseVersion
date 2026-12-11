# Android 灵动岛 · 简体中文版

[简体中文](README.zh-CN.md) · [English](README.en.md) · [Русский](README.md)

灵动岛在 Android 手机前置摄像头上方显示可交互的胶囊。点按即可展开播放器、回复消息、查看导航和下载进度，或使用计时器、秒表和手电筒。

本仓库基于 [Arusaky/Dynamic-Island-](https://github.com/Arusaky/Dynamic-Island-) 的 1.7.4 版本，支持 Android 8.0 及以上版本。

<img src="app/src/main/res/drawable-nodpi/release174_player.webp" width="820" alt="波浪风格播放器与黑胶唱片封面">

## 使用简体中文

在应用里打开 **功能 → 通用 → 语言 → 简体中文**。中文系统可以使用默认的 **跟随系统**。语言设置同时应用于应用界面和灵动岛；Android 系统设置中的应用名称、快捷设置磁贴和无障碍说明随系统语言显示。

1. 安装本仓库构建的 APK 并打开应用，按首次设置的提示开启灵动岛无障碍服务。
2. 需要显示音乐、消息、下载进度或系统时钟活动时，在 **首页 → 权限** 中开启通知访问权限。
3. 使用来电卡片时，按需授予电话、通话记录和联系人权限。Android 12 及以上版本可授予蓝牙权限以显示耳机名称。
4. 在 **外观 → 位置和大小** 中调整胶囊的宽度、高度和偏移，使其对准前置摄像头。

## 功能

| 活动 | 展开后可以做什么 |
| --- | --- |
| 音乐 | 查看封面和同步歌词、拖动进度、播放或暂停、切歌和选择音频输出 |
| 通知 | 阅读并回复受支持的消息，打开来源应用或标为已读 |
| 来电 | 查看联系人与通话时长，接听、拒接或挂断 |
| 导航、打车与配送 | 查看转向、距离、预计到达时间，打开来源应用 |
| 计时器、秒表与闹钟 | 查看剩余时间或睡眠时长，暂停、重置计时 |
| 下载、充电与支付状态 | 查看进度、充电状态和受支持应用的支付提示 |
| 空闲胶囊 | 查看日期、时间和电量，打开天气、计时器、秒表或手电筒 |

当两个活动同时进行时，可以在胶囊旁显示第二个活动气泡。点按或向下滑动可展开胶囊，向上滑动可收起。默认长按打开应用，左右滑动可切换歌曲。

## 源码构建

需要 JDK 17 和 Android SDK 35。Windows 在仓库根目录运行：

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```

macOS 或 Linux 可运行 `./gradlew testDebugUnitTest assembleDebug`。构建完成后，调试 APK 位于 `app/build/outputs/apk/debug/app-debug.apk`。调试 APK 使用调试签名，Android 会按签名校验能否覆盖已安装版本。

简体中文文案位于 [`assets/i18n/zh.json`](app/src/main/assets/i18n/zh.json)，Android 系统可见的文本位于 [`values-zh/strings.xml`](app/src/main/res/values-zh/strings.xml)。同步上游时可运行 `testDebugUnitTest` 检查译文是否保留格式占位符。

## 从原版 1.7.4 覆盖升级

中文版 1.7.4.1 的 `versionCode` 为 54，沿用原版包名 `com.akira.island` 和本地设置存储。用原版发布签名签署后，在原版仍安装的情况下打开升级 APK，Android 会执行原地更新并保留应用数据和设置。如果原来手动选择了其他语言，升级后仍会沿用该选择，可自行切换到简体中文。

发布维护者可运行 `assembleRelease` 生成 `app/build/outputs/apk/release/app-release-unsigned.apk`，再使用原版签名流程签署。原版 1.7.4 发布证书的 SHA-256 为 `c691aa99b1d38518d066066fcb31664374f6a21d65180f7c0565c37a073a12dd`。发布前可用 `apksigner verify --print-certs` 检查升级包的签名。调试包及待签名包无法覆盖原版，请保留已安装的原版及其数据。

## 致谢

原项目使用 Kotlin、Jetpack Compose 和 Material 3。灵动岛交互的部分灵感来自 [Dynamic Island for Windows](https://github.com/mihailkotovski/DynamicIsland)，歌词来源之一为 [LRCLIB](https://lrclib.net)。
