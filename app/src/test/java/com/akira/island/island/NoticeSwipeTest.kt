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
        swipeAction(current, replying, dx, dy, 36f, 56f)

    @Test fun horizontalDismissWorksInBothDirections() {
        assertEquals(NoticeSwipe.CLEAR_NOTIFICATION, banner.swipe(-100f, 12f))
        assertEquals(NoticeSwipe.CLEAR_NOTIFICATION, banner.swipe(100f, -12f))
    }

    @Test fun upHidesWithoutCancellingEvenWithHorizontalDrift() {
        assertEquals(NoticeSwipe.HIDE_BANNER, banner.swipe(0f, -40f))
        assertEquals(NoticeSwipe.HIDE_BANNER, banner.swipe(-75f, -120f))
        assertEquals(NoticeSwipe.HIDE_BANNER, banner.swipe(60f, -95f, replying = true))
        assertEquals(NoticeSwipe.NONE, banner.swipe(0f, -36f))
    }

    @Test fun shortDragsDiagonalTiesAndDownwardSwipesDoNotDismiss() {
        assertEquals(NoticeSwipe.NONE, banner.swipe(56f, 0f))
        assertEquals(NoticeSwipe.NONE, banner.swipe(-14f, -3f))
        assertEquals(NoticeSwipe.NONE, banner.swipe(80f, -80f))
        assertEquals(NoticeSwipe.NONE, banner.swipe(-80f, 100f))
    }

    @Test fun onlyMessagesAcceptSidewaysDismiss() {
        assertEquals(NoticeSwipe.NONE, banner.copy(message = null).swipe(85f, 0f))
        for (style in NoticeStyle.entries.filterNot { it == NoticeStyle.MESSAGE }) {
            val event = banner.copy(style = style, message = null)
            assertEquals(NoticeSwipe.NONE, event.swipe(-110f, 10f))
            assertEquals(NoticeSwipe.HIDE_BANNER, event.swipe(6f, -60f))
        }
    }

    @Test fun replyingExpiredOrReplacedMessageIsProtected() {
        assertEquals(NoticeSwipe.NONE, banner.swipe(-110f, 0f, replying = true))
        assertEquals(NoticeSwipe.NONE, banner.swipe(110f, 0f, current = null))
        assertEquals(NoticeSwipe.NONE, banner.swipe(-110f, 0f, current = banner.id + 1))
        assertEquals(NoticeSwipe.NONE, banner.swipe(0f, -100f, current = banner.id + 1))
    }
}
