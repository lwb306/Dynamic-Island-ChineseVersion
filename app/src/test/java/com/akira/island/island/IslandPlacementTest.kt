package com.akira.island.island

import com.akira.island.data.IslandSettings
import com.akira.island.data.MessageStyle
import com.akira.island.core.AppMessage
import com.akira.island.core.Notice
import com.akira.island.core.NoticeStyle
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import androidx.compose.ui.unit.dp
import com.akira.island.core.BatteryInfo

class IslandPlacementTest {
    @Test fun messagePopupsAndDetailsUseTheExpandedCardAnchor() {
        val message = AppMessage("test", "sender", "App", "Hello", null, null, null)
        val popup = Act.NoticeA(Notice("", icon = Icons.Rounded.ChatBubble, tint = Color.White,
            style = NoticeStyle.MESSAGE, message = message))
        for (style in MessageStyle.entries) {
            val settings = IslandSettings(messageStyle = style, expandBelowStatusBar = true)
            assertEquals(shouldDropBelowStatusBar(Act.Idle, true, settings),
                shouldDropBelowStatusBar(popup, false, settings))
            assertTrue(shouldDropBelowStatusBar(popup, false, settings, detail = true))
            assertTrue(shouldDropBelowStatusBar(popup, false, settings.copy(expandBelowStatusBar = false)))
        }
    }

    @Test fun shortSystemEventsRemainAtTheCamera() {
        val event = Act.NoticeA(Notice("Silent", icon = Icons.Rounded.ChatBubble, tint = Color.White, style = NoticeStyle.PILL))
        assertFalse(shouldDropBelowStatusBar(event, false, IslandSettings(expandBelowStatusBar = true)))
    }

    @Test fun idleAndActiveCapsulesUseTheirOwnHeightWhenPlacingTheSecondActivity() {
        val settings = IslandSettings(fineHeight = 287, activeExtra = 12)
        assertEquals(28.7f, compactCapsuleHeight(Act.Idle, settings).value, 0.001f)
        assertEquals(40.7f, compactCapsuleHeight(Act.ChargingA(BatteryInfo(75)), settings).value, 0.001f)
    }

    @Test fun expandingOverTheBubbleKeepsItsAnchorOnEitherSide() {
        for (left in listOf(false, true)) {
            val compact = islandPlacement(400, 128, 128, 32, 38, 12, 0, left)
            for (w in listOf(130, 168, 234, 380, 420, 365)) {
                val frame = islandPlacement(400, w, 128, 32, 38, 12, 0, left)
                assertEquals(compact.bubbleX, frame.bubbleX)
                assertEquals(200, frame.bodyX + w / 2)
            }
        }
    }

    @Test fun offsetLeavesRoomForTheBubbleAndNegativeSpringOvershootIsClamped() {
        val right = islandPlacement(400, 120, 120, 32, 38, 12, 400, false)
        assertEquals(388, right.bubbleX + 32)
        val left = islandPlacement(400, 120, 120, 32, 38, 12, -400, true)
        assertEquals(12, left.bubbleX)
        assertEquals(islandPlacement(400, 360, 120, 32, 0, 12, 0, true),
            islandPlacement(400, 360, 120, 32, -7, 12, 0, true))
    }
    @Test fun reservedBubbleSpaceKeepsLongTrackLabelsAndBothBubblePositionsOnScreen() {
        val width = 360
        val pad = 12
        val bubble = 37
        val slot = bubble + 6
        val body = islandBodyWidthLimit(width, pad, slot)
        for (left in listOf(false, true)) {
            val result = islandPlacement(width, body, body, bubble, slot, pad, 0, left)
            assertEquals(width / 2, result.bodyX + body / 2)
            assertTrue(result.bubbleX >= pad)
            assertTrue(result.bubbleX + bubble <= width - pad)
        }
    }

    @Test fun expandedPlacementIsOptInAndLeavesCompactIdleAtTheCamera() {
        val normal = IslandSettings()
        val below = normal.copy(expandBelowStatusBar = true)
        assertFalse(shouldDropBelowStatusBar(Act.Idle, true, normal))
        assertFalse(shouldDropBelowStatusBar(Act.Idle, false, below))
        assertTrue(shouldDropBelowStatusBar(Act.Idle, true, below))
    }
}
