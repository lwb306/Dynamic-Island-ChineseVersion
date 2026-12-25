package com.akira.island.data

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class NotificationPresentationTest {
    private val json = Json { ignoreUnknownKeys = true; coerceInputValues = true }

    @Test fun upgradingFollowsTheCalibratedCapsuleAndKeepsTheExpandedCardBelow() {
        val previous = json.decodeIslandSettings(
            """{"fineOffsetY":56,"messageStyle":"PILL","expandBelowStatusBar":true,"cameraGap":34}""")
        val bar = 149f / 3.75f
        assertEquals(MessagePosition.CAPSULE, previous.messagePosition)
        assertEquals(5.6f, previous.messageTopDp(bar), 0.001f)
        assertTrue(previous.expandBelowStatusBar)
        assertEquals(34, previous.cameraGap)
        assertEquals(MessageStyle.PILL, previous.messageStyle)
        val fine = previous.copy(sizeCenterRemainder = 1)
        assertEquals(5.65f, fine.messageTopDp(bar), .001f)
        val below = previous.copy(messagePosition = MessagePosition.STATUS_BAR, expandBelowStatusBar = false)
        assertEquals(164f, below.messageTopDp(bar) * 3.75f, .001f)
        assertEquals(96, below.panelDropRoomDp)
    }

    @Test fun manualDistanceDoesNotTrackCapsuleOrExpandedCardAndSurvivesRestart() {
        val saved = IslandSettings(fineOffsetY = 56, expandBelowStatusBar = true).withMessageTop(197)
        val restored = json.decodeIslandSettings(json.encodeToString(saved))
        assertEquals(MessagePosition.CUSTOM, restored.messagePosition)
        assertEquals(19.7f, restored.messageTopDp(39f), 0.001f)
        assertEquals(5.6f, restored.topOffsetDp, 0.001f)
        assertTrue(restored.expandBelowStatusBar)
        val moved = restored.copy(fineOffsetY = 804, expandBelowStatusBar = false)
        assertEquals(19.7f, moved.messageTopDp(50f), .001f)
        assertEquals(0, moved.panelDropRoomDp)
    }

    @Test fun topAndBottomExtremesRemainInsideTheOverlayWindow() {
        val high = IslandSettings(fineOffsetY = 1200).withMessageTop(-1)
        assertEquals(0f, high.messageTopDp(36f), 0f)
        val low = IslandSettings(notch = true, fineNotchOffsetY = -100).withMessageTop(Int.MAX_VALUE)
        assertEquals(120f, low.messageTopDp(36f), 0f)
        assertEquals(130, low.panelDropRoomDp)
        val imported = json.decodeIslandSettings("""{"messagePosition":"CUSTOM","messageTopTenths":-9999}""")
        assertEquals(0f, imported.messageTopDp(31f), 0f)
        assertEquals(MessagePosition.CAPSULE,
            json.decodeIslandSettings("""{"messagePosition":"FUTURE"}""").messagePosition)
    }

    @Test fun absentPositionPreservesBothLegacySidesAndIconChoices() {
        for (mode in MessageIconMode.entries) {
            for (right in listOf(false, true)) {
                val saved = """{"messageStyle":"PILL","messageIconMode":"${mode.name}","messageIconRight":$right}"""
                val restored = json.decodeFromString<IslandSettings>(saved)
                assertEquals(mode, restored.messageIconMode)
                assertEquals(MessageStyle.PILL, restored.messageStyle)
                assertNull(restored.messageIconPosition)
                assertEquals(if (right) MessageIconPosition.RIGHT else MessageIconPosition.LEFT, restored.notificationIconPosition)
            }
        }
        assertEquals(MessageIconPosition.LEFT, IslandSettings().notificationIconPosition)
        assertEquals(MessageStyle.CARD, IslandSettings().messageStyle)
    }

    @Test fun choosingAPositionReplacesTheLegacyChoiceAndSurvivesRestart() {
        for (position in MessageIconPosition.entries) {
            val settings = IslandSettings(messageIconRight = true, messageIconMode = MessageIconMode.APP)
                .withMessageIconPosition(position)
            val restored = json.decodeFromString<IslandSettings>(json.encodeToString(settings))
            assertEquals(position, restored.notificationIconPosition)
            assertEquals(position == MessageIconPosition.RIGHT, restored.messageIconRight)
            assertEquals(MessageIconMode.APP, restored.messageIconMode)
        }
        // An explicit choice takes precedence even when an older backup contains a conflicting boolean.
        val conflicting = json.decodeFromString<IslandSettings>("""{"messageIconRight":true,"messageIconPosition":"CENTER"}""")
        assertEquals(MessageIconPosition.CENTER, conflicting.notificationIconPosition)
        val future = json.decodeFromString<IslandSettings>("""{"messageIconRight":true,"messageIconPosition":"FUTURE"}""")
        assertEquals(MessageIconPosition.RIGHT, future.notificationIconPosition)
    }

    @Test fun compactCountRemainsTheSameSavedStyle() {
        val restored = json.decodeFromString<IslandSettings>("""{"messageStyle":"ICON","messageIconRight":true}""")
        assertEquals(MessageStyle.ICON, restored.messageStyle)
        assertEquals(MessageIconPosition.RIGHT, restored.notificationIconPosition)
    }

    @Test fun retainedCountIncludesCurrentNotificationExactlyOnce() {
        assertEquals(1, retainedNotificationCount("current", emptyList()))
        assertEquals(1, retainedNotificationCount("current", listOf("current", "current")))
        assertEquals(3, retainedNotificationCount("current", listOf("other", "current", "third", "other")))
        assertEquals(3, retainedNotificationCount("current", listOf("other", "third")))
        assertEquals(2, retainedNotificationCount("current", listOf("other")))
    }
}
