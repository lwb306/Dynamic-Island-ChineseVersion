package com.akira.island.ui

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import androidx.compose.ui.graphics.asAndroidBitmap
import android.graphics.Bitmap
import java.io.File
import com.akira.island.core.IslandBus
import com.akira.island.data.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SettingsExperienceTest {
    private val compose = createAndroidComposeRule<MainActivity>()
    private val seed = object : ExternalResource() {
        override fun before() {
            val instrumentation = InstrumentationRegistry.getInstrumentation()
            instrumentation.runOnMainSync {
                SettingsRepo.init(instrumentation.targetContext)
                SettingsRepo.update { IslandSettings(reduceEffects = true) }
                SettingsRepo.finishSetup(com.akira.island.update.UpdateChecker.currentVersion(instrumentation.targetContext))
            }
        }
    }
    @get:Rule val rules: RuleChain = RuleChain.outerRule(seed).around(compose)
    private fun screenshot(name: String) {
        val dir = File(InstrumentationRegistry.getInstrumentation().targetContext.getExternalFilesDir(null), "settings-previews").apply { mkdirs() }
        val image = compose.onRoot().captureToImage().asAndroidBitmap()
        File(dir, "$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Before fun reset() {
        // Activity launch can finish before its first Compose frame on software emulators.
        compose.waitUntil(timeoutMillis = 60_000) {
            compose.onAllNodes(isRoot()).fetchSemanticsNodes(atLeastOneRootRequired = false).isNotEmpty()
        }
        compose.runOnUiThread {
            SettingsRepo.update { IslandSettings(reduceEffects = true, lastSeenVersion = com.akira.island.update.UpdateChecker.currentVersion(InstrumentationRegistry.getInstrumentation().targetContext)) }
            IslandBus.noticeHold.value = false
        }
        compose.waitForIdle()
        if (compose.onAllNodesWithText("知道了").fetchSemanticsNodes().isNotEmpty()) {
            compose.onNodeWithText("知道了").performClick()
            compose.waitForIdle()
        }
    }
    @After fun cleanup() { compose.runOnUiThread { IslandBus.noticeHold.value = false } }

    private fun openColors() {
        compose.onAllNodesWithText("外观").onLast().performClick()
        compose.onNodeWithText("颜色和边框").performScrollTo().performClick()
    }

    private fun openFeature(label: String) {
        compose.onNodeWithText("功能").performClick()
        compose.onNodeWithText(label).performScrollTo().performClick()
    }

    private fun toggleSetting(label: String, setting: (IslandSettings) -> Boolean) {
        val before = compose.runOnIdle { setting(SettingsRepo.current) }
        val row = compose.onNode(hasText(label) and hasClickAction()).performScrollTo()
        if (before) row.assertIsOn() else row.assertIsOff()
        row.performClick()
        compose.runOnIdle { assertEquals(label, !before, setting(SettingsRepo.current)) }
    }

    private fun increaseSlider(slider: SemanticsNodeInteraction) {
        val info = slider.fetchSemanticsNode().config[SemanticsProperties.ProgressBarRangeInfo]
        val increment = (info.range.endInclusive - info.range.start) / (info.steps + 1)
        slider.performSemanticsAction(SemanticsActions.SetProgress) { assertTrue(it(info.current + increment)) }
    }

    @Test fun borderChoicesAreExclusiveAndPreviewStaysVisible() {
        openColors()
        compose.onNodeWithText("自定义边框").performScrollTo().performClick()
        compose.onNodeWithText("分别设置各边").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(BorderWidths.EDGES, SettingsRepo.current.borderWidths(false)) }
        screenshot("capsule-border-edges")
        compose.onNodeWithTag("appearance-preview").assertIsDisplayed()
        compose.onNodeWithText("统一宽度").performScrollTo().performClick()
        compose.runOnIdle { assertEquals(BorderWidths.UNIFORM, SettingsRepo.current.borderWidths(false)) }
        compose.onNodeWithText("无边框").performScrollTo().performClick()
        compose.runOnIdle { assertFalse(SettingsRepo.current.resolveOutline(false).visible) }
    }

    @Test fun previewDoesNotReleaseOrHoldRealNotifications() {
        openColors()
        compose.runOnIdle { IslandBus.noticeHold.value = true }
        compose.onNodeWithText("卡片").performClick()
        compose.onNodeWithText("消息").performClick()
        compose.onNodeWithTag("appearance-preview").assertIsDisplayed()
        compose.onNodeWithContentDescription("返回").assertIsDisplayed()
        compose.onNodeWithText("颜色和边框").assertIsDisplayed()
        compose.runOnIdle { assertTrue(IslandBus.noticeHold.value) }
        compose.onNodeWithTag("appearance-preview").assertHasNoClickAction()
        compose.onAllNodes(hasAnyAncestor(hasTestTag("appearance-preview")) and hasClickAction()).assertCountEquals(0)
        screenshot("expanded-message")
        compose.onNodeWithText("阴影").performScrollTo()
        compose.onNodeWithTag("appearance-preview").assertIsDisplayed()
        compose.runOnIdle { assertTrue(IslandBus.noticeHold.value) }
    }

    @Test fun systemEventsHaveOneHomeAndHardwareReadings() {
        compose.onNodeWithText("功能").performClick()
        compose.onNodeWithText("行为").performScrollTo().performClick()
        compose.onNodeWithText("VPN").assertDoesNotExist()
        compose.onNodeWithContentDescription("返回").performClick()
        compose.onNodeWithText("系统事件").performScrollTo().performClick()
        compose.onNode(hasText("VPN") and hasClickAction()).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("连接").assertExists()
        screenshot("events-connections")
        compose.onNodeWithText("USB 和无线调试").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("开发者选项").assertExists()
        screenshot("events-debugging")
    }

    @Test fun eventPreviewAndTimingKeepRealEventsSeparate() {
        compose.runOnIdle { SettingsRepo.update { copy(messageSeconds = 7) } }
        openFeature("系统事件")
        compose.onNodeWithContentDescription("VPN, 开启").assertIsDisplayed()
        screenshot("events")
        val duration = compose.onNodeWithContentDescription("显示时长").performScrollTo()
        duration.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "2.5 秒"))
        increaseSlider(duration)
        compose.runOnIdle { assertEquals(3_000, SettingsRepo.current.noticeDurationMs) }
        duration.performSemanticsAction(SemanticsActions.SetProgress) { it(1.5f) }
        compose.runOnIdle { assertEquals(1_500, SettingsRepo.current.noticeDurationMs) }
        duration.performSemanticsAction(SemanticsActions.SetProgress) { it(10f) }
        val delay = compose.onNodeWithContentDescription("显示延迟").performScrollTo()
        delay.performSemanticsAction(SemanticsActions.SetProgress) { it(2.3f) }
        increaseSlider(delay)
        compose.runOnIdle { assertEquals(2_400, SettingsRepo.current.noticeDelayMs) }
        delay.performSemanticsAction(SemanticsActions.SetProgress) { it(3f) }
        compose.runOnIdle {
            assertEquals(10_000, SettingsRepo.current.noticeDurationMs)
            assertEquals(3_000, SettingsRepo.current.noticeDelayMs)
            assertEquals(7, SettingsRepo.current.messageSeconds)
        }
        val realNotice = compose.runOnIdle { IslandBus.notice.value }
        val replay = compose.onNodeWithText("重播")
        if (!replay.isDisplayed()) replay.performScrollTo()
        val replayId = replay.fetchSemanticsNode().id
        replay.performClick()
        assertEquals(replayId, replay.fetchSemanticsNode().id)
        compose.onNodeWithContentDescription("VPN, 开启").assertIsDisplayed()
        compose.onNodeWithText("75%").performScrollTo().performClick()
        compose.onNodeWithContentDescription("耳机, 已连接").assertIsDisplayed()
        compose.runOnIdle { assertEquals(realNotice, IslandBus.notice.value) }
        delay.performScrollTo().performSemanticsAction(SemanticsActions.SetProgress) { it(0f) }
        compose.runOnIdle { assertEquals(0, SettingsRepo.current.noticeDelayMs) }
    }

    @Test fun eventRowsEditExistingSettingsOnce() {
        openFeature("系统事件")
        toggleSetting("充电", IslandSettings::evCharging)
        toggleSetting("电量低", IslandSettings::evLowBattery)
        toggleSetting("Wi-Fi", IslandSettings::evWifi)
        toggleSetting("蓝牙耳机", IslandSettings::evHeadset)
        toggleSetting("USB 设备", IslandSettings::evUsb)
        toggleSetting("VPN", IslandSettings::evVpn)
        toggleSetting("热点", IslandSettings::evHotspot)
        toggleSetting("飞行模式", IslandSettings::evAirplane)
        toggleSetting("勿扰模式", IslandSettings::evDnd)
        toggleSetting("响铃模式", IslandSettings::evRinger)
        toggleSetting("亮度模式", IslandSettings::evBrightness)
        toggleSetting("USB 和无线调试", IslandSettings::evDebugging)
        toggleSetting("请靠近读卡器", IslandSettings::evPayReady)
        toggleSetting("打开银行应用时显示提示", IslandSettings::payHintOnOpen)
        toggleSetting("支付成功", IslandSettings::evPaySuccess)
        toggleSetting("闹钟已设置", IslandSettings::evAlarmSet)
        toggleSetting("在锁屏时锁定", IslandSettings::evLock)
        toggleSetting("设备解锁", IslandSettings::evUnlock)
        compose.runOnIdle {
            assertTrue(NewFeature.WIFI_EVENT.name in SettingsRepo.featureDiscovery.seen.value)
            assertTrue(NewFeature.HEADSET_EVENT.name in SettingsRepo.featureDiscovery.seen.value)
        }
        val wifi = compose.runOnIdle { SettingsRepo.current.evWifi }
        val back = compose.onNodeWithContentDescription("返回")
        if (!back.isDisplayed()) back.performScrollTo()
        back.performClick()
        compose.onNodeWithText("系统事件").performScrollTo().performClick()
        val row = compose.onNode(hasText("Wi-Fi") and hasClickAction()).performScrollTo()
        if (wifi) row.assertIsOn() else row.assertIsOff()
    }

    @Test fun cardGroupsKeepTheirControlsAndMediaSelection() {
        val selected = setOf("com.android.settings")
        compose.runOnIdle {
            SettingsRepo.update { copy(cardMedia = true, mediaOnlySelectedApps = false, mediaAllowedApps = selected,
                cardCharging = true, cardProgress = true, cardLive = true) }
        }
        openFeature("动态卡片")
        screenshot("cards")
        toggleSetting("仅限选定的媒体应用", IslandSettings::mediaOnlySelectedApps)
        compose.onNodeWithText("媒体应用").performScrollTo().performClick()
        compose.onNodeWithText("完成 (1)").performClick()
        toggleSetting("播放器控件", IslandSettings::cardMedia)
        compose.onNodeWithText("媒体应用").assertDoesNotExist()
        toggleSetting("播放器控件", IslandSettings::cardMedia)
        compose.onNodeWithText("已选 1 个应用").assertExists()
        compose.runOnIdle { assertEquals(selected, SettingsRepo.current.mediaAllowedApps) }
        toggleSetting("来电", IslandSettings::cardCall)
        toggleSetting("计时器和秒表", IslandSettings::cardTimer)
        toggleSetting("时钟按钮", IslandSettings::clockAutoTap)
        toggleSetting("语音助手设置的计时器", IslandSettings::timerFromAssistant)
        toggleSetting("闹钟", IslandSettings::cardAlarm)
        toggleSetting("手电筒控件", IslandSettings::cardTorch)
        toggleSetting("录音和屏幕录制", IslandSettings::cardRecording)
        toggleSetting("仅在接通电源时", IslandSettings::chargingBrief)
        toggleSetting("充电指示", IslandSettings::cardCharging)
        toggleSetting("只显示电量百分比", IslandSettings::batteryPercentOnly)
        toggleSetting("总网速", IslandSettings::showNetworkRate)
        toggleSetting("传输进度", IslandSettings::cardProgress)
        toggleSetting("在空闲胶囊中显示网速", IslandSettings::idleNetworkRate)
        toggleSetting("显示新活动横幅", IslandSettings::liveBanner)
        toggleSetting("导航、打车和配送", IslandSettings::cardLive)
        toggleSetting("彩蛋", IslandSettings::easterEggs)
        compose.onNodeWithContentDescription("使用说明").performScrollTo().performClick()
        compose.onNodeWithText("使用说明").assertIsDisplayed()
    }

    @Test fun playerAppearanceHasOneHomeAndUpdatesExistingSettings() {
        compose.onNodeWithText("功能").performClick()
        compose.onNodeWithText("动态卡片").performScrollTo().performClick()
        compose.onNodeWithText("播放器控件").assertIsDisplayed()
        compose.onNodeWithText("播放器样式").assertDoesNotExist()
        compose.onNodeWithText("黑胶封面").assertDoesNotExist()
        screenshot("dynamic-cards")
        compose.onNodeWithContentDescription("返回").performClick()

        compose.onAllNodesWithText("外观").onLast().performClick()
        compose.onNodeWithText("音乐播放器").performScrollTo().performClick()
        compose.onNodeWithText("播放器样式").performScrollTo().performClick()
        compose.onNodeWithText("波浪").performClick()
        compose.onNodeWithText("封面").performScrollTo().performClick()
        compose.onNodeWithText("黑胶唱片").performClick()
        compose.runOnIdle {
            assertEquals(PlayerStyle.WAVES, SettingsRepo.current.playerStyle)
            assertTrue(SettingsRepo.current.vinylArt)
            assertEquals(VinylStyle.RECORD, SettingsRepo.current.vinylStyle)
        }
        screenshot("player-appearance")
        compose.onNodeWithText("胶囊").performClick()
        compose.onNodeWithText("在胶囊中显示歌曲").performScrollTo().performClick()
        compose.onNodeWithText("歌名和歌手").performClick()
        compose.runOnIdle { assertEquals(CompactTrackInfo.TITLE_ARTIST, SettingsRepo.current.compactTrackInfo) }
    }

    @Test fun searchOpensTheCapsulePlayerSettings() {
        compose.onAllNodesWithText("外观").onLast().performClick()
        compose.onNodeWithContentDescription("搜索设置").performClick()
        compose.onNode(hasSetTextAction()).performTextInput("在胶囊中显示歌曲")
        compose.onNode(hasText("在胶囊中显示歌曲") and hasClickAction() and !hasSetTextAction()).performScrollTo().performClick()
        compose.onNodeWithText("播放器样式").assertDoesNotExist()
        compose.onNodeWithText("在胶囊中显示歌曲").assertIsDisplayed()
    }

    @Test fun cardPlacementIsInExpansionAndGlowDetailsStartCollapsed() {
        compose.runOnIdle { SettingsRepo.update { copy(fxGlow = true, expandBelowStatusBar = false) } }
        compose.onAllNodesWithText("外观").onLast().performClick()
        compose.onNodeWithText("效果", substring = false).performScrollTo().performClick()
        compose.onNodeWithText("在状态栏下方显示卡片").assertDoesNotExist()
        compose.onNodeWithText("柔和度").assertDoesNotExist()
        compose.onNodeWithText("高级设置").performScrollTo().performClick()
        compose.onNodeWithText("柔和度").performScrollTo().assertIsDisplayed()
        screenshot("glow-controls")
        compose.onNodeWithContentDescription("返回").performClick()

        compose.onNodeWithText("灵动岛展开动画").performScrollTo().performClick()
        compose.onNodeWithText("在状态栏下方显示卡片").performScrollTo().performClick()
        compose.runOnIdle { assertTrue(SettingsRepo.current.expandBelowStatusBar) }
    }
}
