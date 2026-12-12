package com.akira.island.data

import org.junit.Assert.*
import org.junit.Test

class SettingsSearchTest {
    @Test fun multilingualCaseAndAccentsMatch() {
        assertTrue(matchesSettingsSearch("大小", "位置和大小"))
        assertTrue(matchesSettingsSearch("热点 USB", "热点 usb 调试"))
        assertTrue(matchesSettingsSearch("francais", "Français"))
    }
    @Test fun allWordsAreRequiredAndBlankQueryListsEverything() {
        assertTrue(matchesSettingsSearch("  music   player ", "Music and player controls"))
        assertFalse(matchesSettingsSearch("music timer", "Music and player controls"))
        assertTrue(matchesSettingsSearch("", "Any setting"))
    }
}
