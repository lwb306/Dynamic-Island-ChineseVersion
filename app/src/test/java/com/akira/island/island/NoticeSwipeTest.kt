package com.akira.island.island

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubble
import com.akira.island.core.AppMessage
import com.akira.island.core.Notice
import com.akira.island.core.NoticeStyle
import com.akira.island.core.Tints
import org.junit.Assert.*
import org.junit.Test

class NoticeSwipeTest {
    private val banner = Notice("Message", icon = Icons.Rounded.ChatBubble, tint = Tints.Blue,
        style = NoticeStyle.MESSAGE, message = AppMessage("key", "chat", "App", "Test", null, null, null))

    private fun Notice.swipe(dx: Float, dy: Float, current: Long? = id, replying: Boolean = false) =
        dismissedBySwipe(current, replying, dx, dy, 36f, 56f)

    @Test fun horizontalDismissWorksInBothDirections() {
        assertTrue(banner.swipe(-100f, 12f))
        assertTrue(banner.swipe(100f, -12f))
    }

    @Test fun shortDragsDiagonalTiesAndDownwardSwipesDoNotDismiss() {
        assertFalse(banner.swipe(56f, 0f))
        assertFalse(banner.swipe(-14f, -3f))
        assertFalse(banner.swipe(80f, 80f))
        assertFalse(banner.swipe(-80f, 100f))
    }

    @Test fun onlyMessagesAcceptSidewaysDismissAndUpwardBehaviorIsUnchanged() {
        assertTrue(banner.swipe(0f, -40f))
        assertFalse(banner.copy(message = null).swipe(85f, 0f))
        for (style in NoticeStyle.entries.filterNot { it == NoticeStyle.MESSAGE }) {
            val event = banner.copy(style = style, message = null)
            assertFalse(event.swipe(-110f, 10f))
            assertTrue(event.swipe(6f, -60f))
        }
    }

    @Test fun replyingExpiredOrReplacedMessageIsProtected() {
        assertFalse(banner.swipe(-110f, 0f, replying = true))
        assertFalse(banner.swipe(110f, 0f, current = null))
        assertFalse(banner.swipe(-110f, 0f, current = banner.id + 1))
        assertFalse(banner.swipe(0f, -100f, current = banner.id + 1))
    }
}
