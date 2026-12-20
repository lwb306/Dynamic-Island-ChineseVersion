package com.akira.island.island

import android.graphics.Bitmap
import android.os.Build
import android.os.PowerManager
import android.view.View
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.akira.island.core.AlarmInfo
import com.akira.island.core.BatteryInfo
import com.akira.island.core.IslandBus
import com.akira.island.data.*
import com.akira.island.service.HotspotStatus
import com.akira.island.service.OverlayLifecycleOwner
import com.akira.island.service.StepRepo
import com.akira.island.service.WeatherInfo
import com.akira.island.service.WeatherRepo
import com.akira.island.ui.LocalPageRate
import com.akira.island.ui.MainActivity
import com.akira.island.ui.PageRateEffect
import com.akira.island.ui.PageRateRequests
import com.akira.island.update.UpdateChecker
import org.junit.*
import org.junit.Assert.*
import org.junit.rules.ExternalResource
import org.junit.rules.RuleChain
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class BriefPanelDeviceTest {
    private val compose = createAndroidComposeRule<MainActivity>()
    private var oldExtras = ExtraSettings()
    private var oldSettings = IslandSettings()
    private var oldWeather: WeatherInfo? = null
    private var oldSteps: Long? = null
    private var oldAlarm: AlarmInfo? = null
    private var oldLocked = false
    private var oldWeatherError: String? = null
    private var oldWeatherLoading = false
    private val seed = object : ExternalResource() {
        override fun before() {
            val context = InstrumentationRegistry.getInstrumentation().targetContext
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                SettingsRepo.init(context); ExtrasRepo.init(context)
                oldSettings = SettingsRepo.current; oldExtras = ExtrasRepo.state.value
                oldSteps = StepRepo.count.value; oldWeather = WeatherRepo.state.value
                oldWeatherError = WeatherRepo.error.value; oldWeatherLoading = WeatherRepo.loading.value
                oldAlarm = IslandBus.nextAlarm.value; oldLocked = IslandBus.locked.value
                SettingsRepo.update { IslandSettings(reduceEffects = true, autoUpdateCheck = false,
                    lastSeenVersion = UpdateChecker.currentVersion(context), quickActions = emptyList()) }
                ExtrasRepo.update { ExtraSettings(briefEnabled = true, steps = true, weatherEnabled = true,
                    weatherCity = "测试城市", latitude = 50.0, longitude = 30.0) }
                StepRepo.count.value = 4_567
                WeatherRepo.state.value = WeatherInfo("测试城市", 12.0, 0, System.currentTimeMillis())
                WeatherRepo.error.value = null; WeatherRepo.loading.value = false
                IslandBus.locked.value = false
                IslandBus.nextAlarm.value = AlarmInfo(System.currentTimeMillis() + 3_600_000, null, null)
            }
        }
        override fun after() {
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                ExtrasRepo.update { oldExtras }; SettingsRepo.update { oldSettings }
                StepRepo.count.value = oldSteps; WeatherRepo.state.value = oldWeather
                WeatherRepo.error.value = oldWeatherError; WeatherRepo.loading.value = oldWeatherLoading
                IslandBus.nextAlarm.value = oldAlarm; IslandBus.locked.value = oldLocked
            }
        }
    }
    @get:Rule val rules: RuleChain = RuleChain.outerRule(seed).around(compose)

    private fun content(width: Int = 320, scale: Int = 100, fontScale: Float = 1f, actions: List<QuickAction> = emptyList()) {
        compose.runOnUiThread {
            compose.activity.setContent {
                IslandTheme {
                    val density = LocalDensity.current
                    CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale)) {
                        Box(Modifier.fillMaxSize().background(Color.Black).padding(top = 24.dp), contentAlignment = Alignment.TopCenter) {
                            ExpandedContent(Act.Idle, SettingsRepo.current.copy(contentScale = scale, quickActions = actions), null, BatteryInfo(62), width.dp)
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    private fun screenshot(name: String) {
        val dir = File(compose.activity.getExternalFilesDir(null), "brief-previews").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use {
            compose.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it)
        }
    }

    private fun assertTextFits(node: SemanticsNodeInteraction) {
        node.performSemanticsAction(SemanticsActions.GetTextLayoutResult) { get ->
            val results = mutableListOf<TextLayoutResult>()
            assertTrue(get(results))
            val layout = results.single()
            assertEquals(1, layout.lineCount)
            assertFalse(layout.isLineEllipsized(0))
            assertFalse(layout.didOverflowHeight)
            assertTrue(layout.multiParagraph.maxIntrinsicWidth <= layout.size.width + 1f)
        }
    }

    @Test fun narrowAndScaledClockPagesKeepTimeBatteryAndAlarmInsideTheCard() {
        for (style in BriefClockStyle.entries) {
            compose.runOnUiThread { ExtrasRepo.update { copy(briefClockStyle = style) } }
            content(width = 216, scale = 130, fontScale = 1.3f)
            compose.onNodeWithTag("brief-previous").assertIsNotEnabled()
            compose.onNodeWithTag("brief-clock").performScrollTo().assertIsDisplayed()
            if (style != BriefClockStyle.SPLIT) {
                assertTextFits(compose.onNode(hasAnyAncestor(hasTestTag("brief-clock")) and
                    SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true))
            }
            compose.onNodeWithTag("brief-alarm").performScrollTo().assertIsDisplayed().assertHasClickAction()
            compose.onNodeWithTag("brief-battery").assertIsDisplayed()
            val page = compose.onNodeWithTag("brief-page-0").fetchSemanticsNode().boundsInRoot
            for (tag in listOf("brief-battery", "brief-alarm")) {
                val bounds = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
                assertTrue("$tag must fit the page width", bounds.left >= page.left - 1 && bounds.right <= page.right + 1)
                assertTrue("$tag must fit the finite page height", bounds.top >= page.top - 1 && bounds.bottom <= page.bottom + 1)
            }
            screenshot("narrow-${style.name.lowercase()}")
        }
    }

    @Test fun pagerSupportsSwipesAndButtonsAndLockImmediatelyRemovesPrivateContentAndActions() {
        compose.runOnUiThread {
            ExtrasRepo.update { copy(controls = true, contacts = listOf(ContactShortcut("Private person", "content://com.android.contacts/contacts/1"))) }
        }
        content(actions = listOf(QuickAction.FLASHLIGHT))
        screenshot("standard-clock")
        compose.onNodeWithTag("brief-pages").performTouchInput { swipeLeft() }
        compose.onNodeWithTag("brief-weather-city").assertTextEquals("测试城市").assertIsDisplayed()
        compose.onNode(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "第 2 页，共 3 页：天气")).assertExists()
        compose.onNodeWithTag("brief-next").performClick()
        compose.onNodeWithTag("brief-next").assertIsNotEnabled()
        compose.onNodeWithTag("brief-step-count").assertIsDisplayed()
        compose.onNodeWithText("4,567").assertIsDisplayed()
        compose.onNode(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "第 3 页，共 3 页：今日步数")).assertExists()
        compose.runOnIdle { IslandBus.locked.value = true }
        compose.onNodeWithTag("brief-weather-city").assertDoesNotExist()
        compose.onNodeWithTag("brief-step-count").assertDoesNotExist()
        compose.onNodeWithText("Private person").assertDoesNotExist()
        compose.onNodeWithText("媒体音量").assertDoesNotExist()
        compose.onNodeWithText("手电筒").assertDoesNotExist()
        compose.onNode(hasText("解锁手机后查看") and hasAnyAncestor(hasTestTag("brief-page-2"))).assertIsDisplayed()
        compose.onNodeWithTag("brief-previous").performClick()
        compose.onNode(hasText("解锁手机后查看") and hasAnyAncestor(hasTestTag("brief-page-1"))).assertIsDisplayed()
        compose.onNodeWithTag("brief-weather-city").assertDoesNotExist()
        compose.onNodeWithTag("brief-step-count").assertDoesNotExist()
        compose.onNodeWithTag("brief-previous").performClick()
        compose.onNodeWithTag("brief-clock").assertIsDisplayed()
        compose.onNodeWithTag("brief-alarm").assertHasNoClickAction()
        screenshot("locked-clock")
        compose.runOnIdle { IslandBus.locked.value = false }
        compose.onNodeWithTag("brief-alarm").assertHasClickAction()
        compose.onNodeWithTag("brief-next").performClick()
        compose.onNodeWithTag("brief-weather-city").assertIsDisplayed()
        compose.onNodeWithTag("brief-pages").performTouchInput { swipeRight() }
        compose.onNodeWithTag("brief-clock").assertIsDisplayed()
    }

    @Test fun optingOutRestoresTheExistingHeaderAndSingleStepsRow() {
        compose.runOnUiThread { ExtrasRepo.update { copy(briefEnabled = false) } }
        content()
        compose.onNodeWithTag("brief-panel").assertDoesNotExist()
        compose.onNodeWithText("今日步数: 4567").assertIsDisplayed()
        compose.onAllNodesWithText("62%").assertCountEquals(1)
        compose.runOnUiThread { ExtrasRepo.update { copy(briefEnabled = true) } }
        compose.onNodeWithTag("brief-panel").assertIsDisplayed()
        compose.onNodeWithText("今日步数: 4567").assertDoesNotExist()
        compose.onAllNodesWithText("62%").assertCountEquals(1)
    }

    @Test fun ordinaryDigitalAndStepsPagesWrapTheirContentInsteadOfReserving240Dp() {
        compose.runOnUiThread { IslandBus.nextAlarm.value = null }
        content()
        val density = compose.activity.resources.displayMetrics.density
        var bounds = compose.onNodeWithTag("brief-panel").fetchSemanticsNode().boundsInRoot
        assertTrue("Default digital Brief should fit within 190dp, was ${bounds.height / density}", bounds.height <= 190 * density)
        compose.onNodeWithTag("brief-clock").assertIsDisplayed()
        compose.onNodeWithTag("brief-battery").assertIsDisplayed()
        screenshot("compact-clock")
        compose.onNodeWithTag("brief-next").performClick()
        compose.onNodeWithTag("brief-weather-city").assertIsDisplayed()
        compose.onNodeWithTag("brief-next").performClick()
        bounds = compose.onNodeWithTag("brief-panel").fetchSemanticsNode().boundsInRoot
        assertTrue("Steps should not reserve blank vertical space", bounds.height <= 190 * density)
        compose.onNodeWithTag("brief-step-count").assertIsDisplayed()
        screenshot("compact-steps")
    }

    @Test fun weatherOnSecondPageUpdatesBeforeTheNextClockTick() {
        compose.runOnUiThread { WeatherRepo.state.value = null }
        content()
        compose.onNodeWithTag("brief-next").performClick()
        compose.onNodeWithText("暂时无法获取天气").assertIsDisplayed()
        compose.runOnIdle {
            WeatherRepo.state.value = WeatherInfo("测试城市", 24.0, 0, System.currentTimeMillis())
        }
        compose.onNodeWithText("24°C").assertIsDisplayed()
        compose.onNodeWithTag("brief-weather-refresh").assertIsEnabled()
        screenshot("weather-ready")
    }

    @Test fun overviewRequests120DuringMotionThenRestoresWindowAndView() {
        Assume.assumeTrue(Build.VERSION.SDK_INT >= 35)
        val power = compose.activity.getSystemService(PowerManager::class.java)
        Assume.assumeFalse(power.isPowerSaveMode)
        lateinit var host: View
        compose.runOnUiThread {
            compose.activity.setContent {
                host = LocalView.current
                IslandTheme {
                    ExpandedContent(Act.Idle, SettingsRepo.current.copy(reduceEffects = false), null,
                        BatteryInfo(62), 320.dp)
                }
            }
        }
        compose.waitForIdle()
        fun windowRate() = (host.rootView.layoutParams as WindowManager.LayoutParams).preferredRefreshRate
        val previous = compose.runOnIdle { windowRate() to host.requestedFrameRate }
        compose.mainClock.autoAdvance = false
        try {
            compose.onNodeWithTag("brief-next").performClick()
            compose.mainClock.advanceTimeBy(64)
            compose.runOnIdle {
                assertEquals(120f, windowRate(), 0f)
                assertEquals(120f, host.requestedFrameRate, 0f)
            }
            compose.mainClock.advanceTimeBy(1800)
            compose.onNodeWithTag("brief-weather-city").assertIsDisplayed()
            compose.runOnIdle {
                assertEquals(previous.first, windowRate(), 0f)
                assertEquals(previous.second, host.requestedFrameRate, 0f)
            }
        } finally {
            compose.mainClock.autoAdvance = true
        }
    }

    @Test fun hidingTheOverlayReleasesBothPageRequestsEvenWhenAnimationIsPaused() {
        val events = mutableListOf<Boolean>()
        val requests = PageRateRequests {
            events.add(true)
            val restore: () -> Unit = { events.add(false) }
            restore
        }
        val owner = compose.runOnIdle { OverlayLifecycleOwner().apply { create() } }
        try {
            compose.runOnUiThread {
                compose.activity.setContent {
                    CompositionLocalProvider(LocalLifecycleOwner provides owner, LocalPageRate provides requests) {
                        IslandTheme {
                            PageRateEffect(true)
                            PageRateEffect(true)
                        }
                    }
                }
            }
            compose.runOnIdle {
                assertEquals(listOf(true), events)
                owner.setActive(false)
                assertEquals(listOf(true, false), events)
                owner.setActive(true)
                assertEquals(listOf(true, false, true), events)
            }
        } finally {
            compose.runOnUiThread { owner.destroy() }
        }
        assertEquals(listOf(true, false, true, false), events)
    }

    @Test fun tabReversalAndDisposalRestoreRateButLiveUpdatesDoNotRequestIt() {
        val events = mutableListOf<Boolean>()
        val requests = PageRateRequests {
            events.add(true)
            val restore: () -> Unit = { events.add(false) }
            restore
        }
        val hot = Act.HotspotA(HotspotStatus(true, 1))
        val page = mutableStateOf<Act>(hot)
        // 冻结动画时钟时，每次写入都要在推进下一帧前提交，避免连续两次切换被合并。
        fun select(next: Act) = Snapshot.withMutableSnapshot { page.value = next }
        val present = mutableStateOf(true)
        val motion = TabMotion()
        compose.runOnUiThread {
            compose.activity.setContent {
                IslandTheme {
                    CompositionLocalProvider(
                        LocalActivities provides listOf(hot, Act.Idle, Act.Galaxy),
                        LocalPageRate provides requests,
                    ) {
                        if (present.value) {
                            TabbedPages(page.value, SettingsRepo.current.copy(reduceEffects = false), motion) {
                                Box(Modifier.fillMaxWidth().height(120.dp))
                            }
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        try {
            compose.runOnIdle { select(Act.HotspotA(HotspotStatus(true, 2))) }
            compose.mainClock.advanceTimeBy(64)
            compose.runOnIdle {
                assertTrue(events.isEmpty())
                motion.swipe(Act.Idle.id, left = true)
                select(Act.Idle)
            }
            compose.mainClock.advanceTimeBy(64)
            compose.runOnIdle {
                assertEquals(listOf(true), events)
                motion.swipe(hot.id, left = false)
                select(hot)
            }
            compose.mainClock.advanceTimeBy(48)
            compose.runOnIdle { assertEquals(listOf(true), events) }
            compose.mainClock.advanceTimeBy(700)
            compose.runOnIdle {
                assertEquals(listOf(true, false), events)
                select(Act.Galaxy)
            }
            compose.mainClock.advanceTimeBy(64)
            compose.runOnIdle {
                assertEquals(listOf(true, false, true), events)
                Snapshot.withMutableSnapshot { present.value = false }
            }
            compose.mainClock.advanceTimeByFrame()
            compose.runOnIdle { assertEquals(listOf(true, false, true, false), events) }
        } finally {
            compose.mainClock.autoAdvance = true
        }
    }

    @Test fun disabledWeatherKeepsSecondPageAndStepsRemainThird() {
        compose.runOnUiThread { ExtrasRepo.update { copy(weatherEnabled = false) } }
        content()
        compose.onNodeWithTag("brief-next").performClick()
        compose.onNodeWithText("在“更多控件”中选择城市并启用天气").assertIsDisplayed()
        compose.onNodeWithTag("brief-weather-refresh").assertDoesNotExist()
        compose.onNodeWithTag("brief-next").performClick()
        compose.onNodeWithTag("brief-step-count").assertIsDisplayed()
    }

    @Test fun weatherDistinguishesLoadingAndErrorsAndHidesRefreshWhileLocked() {
        compose.runOnUiThread {
            WeatherRepo.state.value = null
            WeatherRepo.error.value = "天气更新失败，请检查网络连接。"
        }
        content()
        compose.onNodeWithTag("brief-next").performClick()
        compose.onNodeWithText("天气更新失败，请检查网络连接。").assertIsDisplayed()
        compose.onNodeWithTag("brief-weather-refresh").assertIsEnabled().assertHasClickAction()
        compose.onNodeWithTag("brief-weather-city").assertTextEquals("测试城市")
        screenshot("weather-error")
        compose.runOnIdle { WeatherRepo.error.value = null; WeatherRepo.loading.value = true }
        compose.onNodeWithText("正在加载天气…").assertIsDisplayed()
        compose.onNodeWithTag("brief-weather-refresh").assertIsNotEnabled()
        compose.runOnIdle { IslandBus.locked.value = true }
        compose.onNodeWithTag("brief-weather-city").assertDoesNotExist()
        compose.onNodeWithTag("brief-weather-refresh").assertDoesNotExist()
        compose.onNodeWithText("正在加载天气…").assertDoesNotExist()
    }
}
