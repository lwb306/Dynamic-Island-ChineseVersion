package com.akira.island.core

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update

/** 只存放尚未展示的横幅。系统通知和岛内历史由各自的服务管理。 */
internal class NoticeQueue {
    // 同一条系统通知可以多次更新，每次入队都应视为独立的展示请求。
    class Entry(val notice: Notice)
    private val pending = MutableStateFlow<List<Entry>>(emptyList())
    val hasPending = pending.map { it.isNotEmpty() }

    fun post(notice: Notice) {
        val entry = Entry(notice)
        pending.update { if (it.size < CAPACITY) it + entry else it.drop(1) + entry }
    }

    suspend fun next(): Entry = pending.first { it.isNotEmpty() }.first()

    /** 显示延迟期间仍可撤回。只有原来的队首请求还在时才展示它。 */
    fun consume(entry: Entry): Boolean {
        val before = pending.getAndUpdate { if (it.firstOrNull() === entry) it.drop(1) else it }
        return before.firstOrNull() === entry
    }

    fun removeMessage(key: String) {
        pending.update { entries -> entries.filterNot { it.notice.message?.key == key } }
    }

    fun hideQueuedFrom(current: Notice) {
        val pkg = current.messagePackage() ?: return
        pending.update { entries -> entries.filterNot { it.notice.messagePackage() == pkg } }
    }

    private fun Notice.messagePackage(): String? =
        if (style == NoticeStyle.MESSAGE) message?.pkg?.takeIf { it.isNotBlank() } else null

    private companion object {
        const val CAPACITY = 64
    }
}
