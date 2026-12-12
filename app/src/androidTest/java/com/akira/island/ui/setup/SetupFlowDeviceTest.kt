package com.akira.island.ui.setup

import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.akira.island.data.SettingsRepo
import com.akira.island.ui.IslandTheme
import com.akira.island.ui.MainActivity
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SetupFlowDeviceTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    @Test fun requiredPermissionsUnlockStyleThenActivitiesThenHome() {
        val access = mutableStateOf(SetupAccess(false, false, false))
        val original = SettingsRepo.current
        var finished = false
        try {
            compose.runOnUiThread {
                SettingsRepo.update { copy(liquidGlass = false, evHotspot = false, reduceEffects = true) }
                compose.activity.setContent {
                    IslandTheme { SetupFlow(access.value, {}, {}, {}, {}) { finished = true } }
                }
            }
            val next = compose.onNodeWithTag("setup-next")
            next.assertIsNotEnabled()
            compose.runOnIdle { access.value = SetupAccess(true, false, true) }
            next.assertIsNotEnabled()
            compose.runOnIdle { access.value = SetupAccess(true, true, false) }
            compose.onAllNodesWithContentDescription("已授权").assertCountEquals(2)
            next.assertIsEnabled().performClick()
            compose.onNodeWithText("你的灵动岛").assertExists()
            compose.onNodeWithText("玻璃效果").performScrollTo().performClick()
            compose.runOnIdle { assertTrue(SettingsRepo.current.liquidGlass) }
            next.performClick()
            compose.onNodeWithText("你的活动").assertExists()
            compose.onNodeWithText("热点").performScrollTo().performClick()
            compose.runOnIdle { assertTrue(SettingsRepo.current.evHotspot) }
            next.performClick()
            compose.onNodeWithText("灵动岛已就绪！").assertExists()
            next.performClick()
            compose.runOnIdle { assertTrue(finished) }
        } finally {
            compose.runOnIdle { SettingsRepo.update { original } }
        }
    }
}
