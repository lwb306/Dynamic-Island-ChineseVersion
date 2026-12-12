package com.akira.island.data

import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class SettingsCompatibilityTest {
    private val json = Json { ignoreUnknownKeys = true }

    @Test fun previousSettingsKeepUserChoicesAndInheritNewAppearance() {
        val previous = """{"width":120,"height":34,"outline":true,"outlineColor":4281554280,"outlineWidth":2.5,"language":"KK","landscape":"CAMERA","messageStyle":"PILL","quickActions":["TIMER","DND"]}"""
        val settings = json.decodeFromString<IslandSettings>(previous)
        assertEquals(120, settings.width)
        assertEquals(34, settings.height)
        assertEquals(2.5f, settings.outlineWidth, 0f)
        assertEquals(LandscapeMode.CAMERA, settings.landscape)
        assertEquals(MessageStyle.PILL, settings.messageStyle)
        assertEquals(listOf(QuickAction.TIMER, QuickAction.DND), settings.quickActions)
        assertEquals(-1, settings.cornerRadius)
        assertEquals(-1f, settings.expandedOutlineWidth, 0f)
        assertEquals(-1f, settings.outlineLeftWidth, 0f)
        assertFalse(settings.expandedColorEnabled)
        assertFalse(settings.swipeActivities)
    }

    @Test fun previousLanguagesAreIgnoredWithoutLosingUserSettings() {
        for (code in listOf("SYSTEM", "RU", "EN", "ID", "PT", "KK", "FR", "ES", "TR", "UK", "ZH", "unknown")) {
            val old = """{"language":"$code","width":137,"evHotspot":true,"cardMedia":false,"evWifiOff":false,"evWifiOn":false}"""
            val current = json.decodeIslandSettings(old)
            assertEquals(137, current.width)
            assertTrue(current.evHotspot)
            assertFalse(current.cardMedia)
            assertFalse(current.evWifi)
            assertFalse(json.encodeToString(current).contains("\"language\""))
        }
    }

    @Test fun newAppearanceSurvivesRestart() {
        val before = IslandSettings(
            cornerRadius = 8, expandedCornerRadius = 24,
            outlineTopWidth = 0f, outlineRightWidth = 2f, outlineBottomWidth = 4f, outlineLeftWidth = 1f,
            expandedOutlineWidth = 3f, expandedOutlineOpacity = 45,
            expandedColorEnabled = true, expandedColor = 0xFF1A2238,
            expandedMaxHeight = 240, messageIconMode = MessageIconMode.NONE,
            idleClockBattery = true, hideOnAod = true,
        )
        assertEquals(before, json.decodeFromString<IslandSettings>(json.encodeToString(before)))
    }

    @Test
    fun precisionAndNewOptionsRoundTripWithOldPlacementDefaults() {
        val legacy = json.decodeFromString<IslandSettings>("""{"width":101,"height":33,"offsetX":-7,"offsetY":19}""")
        assertEquals(101f, legacy.widthDp, 0f)
        assertEquals(-7f, legacy.offsetXDp, 0f)
        assertEquals(19f, legacy.topOffsetDp, 0f)
        val edited = legacy.copy(fineWidth = 1015, fineHeight = 331, fineOffsetX = -73, fineOffsetY = 194,
            fineNotchOffsetY = -19, mediaOnlySelectedApps = true, mediaAllowedApps = setOf("com.example.player"),
            idleNetworkRate = true, expandStyle = ExpandStyle.HYPEROS)
        val restored = json.decodeFromString<IslandSettings>(json.encodeToString(edited))
        assertEquals(edited, restored)
        assertEquals(101.5f, restored.widthDp, 0f)
        assertEquals(33.1f, restored.heightDp, 0f)
        assertEquals(-7.3f, restored.offsetXDp, 0f)
        assertEquals(19.4f, restored.topOffsetDp, 0f)
        assertEquals(-1.9f, restored.copy(notch = true).topOffsetDp, 0f)
    }
}
