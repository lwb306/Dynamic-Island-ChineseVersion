package com.akira.island.core

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubble
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class NoticeQueueTest {
    private val queue = NoticeQueue()
    private fun banner(key: String, pkg: String = "example.chat") =
        Notice("消息", icon = Icons.Rounded.ChatBubble, tint = Tints.Blue, style = NoticeStyle.MESSAGE,
            message = AppMessage(key, pkg, "同名应用", key, null, null, null))

    private fun assertWaiting(vararg expected: Notice) = runBlocking {
        for (notice in expected) {
            assertTrue(queue.hasPending.first())
            val entry = queue.next()
            assertSame(notice, entry.notice)
            assertTrue(queue.consume(entry))
        }
        assertFalse(queue.hasPending.first())
    }

    @Test fun swipeHidesAllConversationsAndOnlyTheSelectedPackage() {
        val current = banner("群聊")
        val other = banner("群聊", "example.chat.work")
        val event = current.copy(style = NoticeStyle.WIDE, message = null, openPkg = "example.chat")
        val last = banner("联系人", "example.mail")
        listOf(banner("群聊"), other, banner("私聊"), event, last, banner("群聊")).forEach(queue::post)
        queue.hideQueuedFrom(current)
        assertWaiting(other, event, last)
    }

    @Test fun noCooldownEvenForAnImmediateRepostOfTheSameNotification() {
        val current = banner("群聊")
        repeat(64) { queue.post(banner("排队消息$it")) }
        queue.hideQueuedFrom(current)
        assertWaiting()
        queue.post(current)
        val next = banner("群聊")
        queue.post(next)
        assertWaiting(current, next)
    }

    @Test fun delayCannotResurrectAHiddenEntryOrConsumeItsReplacement() = runBlocking {
        val same = banner("私聊")
        queue.post(same)
        val delayed = queue.next()
        queue.hideQueuedFrom(banner("群聊"))
        queue.post(same)
        assertFalse(queue.consume(delayed))
        val replacement = queue.next()
        assertSame(same, replacement.notice)
        assertTrue(queue.consume(replacement))
    }

    @Test fun cancellingOneKeyDoesNotHideOtherConversations() {
        val other = banner("私聊")
        val fresh = banner("群聊")
        listOf(banner("群聊"), other, banner("群聊")).forEach(queue::post)
        queue.removeMessage("群聊")
        queue.post(fresh)
        assertWaiting(other, fresh)
    }

    @Test fun nonMessageAndBlankPackageCannotGroupUnrelatedBanners() {
        val unknown = banner("未知", "")
        val regular = banner("普通")
        queue.post(unknown)
        queue.post(regular)
        queue.hideQueuedFrom(banner("事件").copy(style = NoticeStyle.SENT))
        queue.hideQueuedFrom(banner("无包名", ""))
        assertWaiting(unknown, regular)
    }

    @Test fun largeBurstDropsOldestAndFreesSpaceAfterSwipe() {
        val messages = List(80) { banner("$it", if (it % 2 == 0) "example.chat" else "example.other") }
        messages.forEach(queue::post)
        queue.hideQueuedFrom(banner("当前"))
        val fresh = banner("新消息")
        queue.post(fresh)
        assertWaiting(*(messages.takeLast(64).filter { it.message?.pkg == "example.other" } + fresh).toTypedArray())
    }
}
