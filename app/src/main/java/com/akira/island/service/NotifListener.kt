package com.akira.island.service

import android.app.Notification
import android.app.PendingIntent
import android.app.Person
import android.os.Build
import android.content.Context
import android.content.ComponentName
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.view.View
import android.view.ViewGroup
import android.widget.Chronometer
import android.widget.FrameLayout
import android.widget.RemoteViews
import android.widget.TextView
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import com.akira.island.core.CallInfo
import com.akira.island.core.ChronoInfo
import com.akira.island.core.IslandBus
import com.akira.island.core.LiveKind
import com.akira.island.core.ProgressInfo
import com.akira.island.data.SettingsRepo

/**
 * Доступ к уведомлениям даёт две вещи: медиасессии всех плееров
 * и уведомления с прогрессом или секундомером (загрузки, Часы, звонки).
 */
class NotifListener : NotificationListenerService() {
    private var media: MediaMonitor? = null
    private val handler = Handler(Looper.getMainLooper())
    private var reconnectAttempts = 0
    private val reconnect = Runnable {
        requestReconnect(this)
    }

    override fun onListenerConnected() {
        SettingsRepo.init(this)
        handler.removeCallbacks(reconnect)
        reconnectAttempts = 0
        connected = this
        media?.stop()
        media = MediaMonitor(applicationContext).also { it.start() }
        // Уже висящие уведомления разбираем без показа сообщений — они не новые
        val existing = runCatching { activeNotifications }.getOrNull()
        runCatching {
            if (existing != null) HotspotMonitor.rescan(this, existing.toList())
            else HotspotMonitor.notificationsUnavailable()
        }
        existing?.forEach { postSafely(it, initial = true) }
    }

    override fun onListenerDisconnected() {
        if (connected === this) HotspotMonitor.notificationsUnavailable()
        if (connected === this) connected = null
        media?.stop()
        media = null
        IslandBus.progress.value = emptyMap()
        IslandBus.chrono.value = emptyMap()
        IslandBus.calls.value = emptyMap()
        IslandBus.live.value = emptyMap()
        IslandBus.ringingAlarms.value = emptySet()
        // The platform may unbind the listener after pressure or a package update. Rebind without
        // revoking access or asking the user to reinstall; cap retries to avoid a restart loop.
        if (reconnectAttempts < 3) {
            reconnectAttempts++
            handler.postDelayed(reconnect, reconnectAttempts * 2_000L)
        }
    }

    override fun onDestroy() {
        if (connected === this) HotspotMonitor.notificationsUnavailable()
        if (connected === this) connected = null
        handler.removeCallbacksAndMessages(null)
        media?.stop()
        media = null
        super.onDestroy()
    }

    companion object {
        @Volatile private var connected: NotifListener? = null
        private var lastReconnectAt = -30_000L

        val isConnected: Boolean get() = connected != null

        /** Called by keep-alive/on-resume only while notification access is already granted. */
        @Synchronized
        fun requestReconnect(context: Context): Boolean {
            if (isConnected) return false
            val now = SystemClock.elapsedRealtime()
            if (now - lastReconnectAt < 30_000L) return false
            lastReconnectAt = now
            return runCatching {
                requestRebind(ComponentName(context, NotifListener::class.java))
                true
            }.getOrDefault(false)
        }

        /** Never offer cancellation for foreground services, calls, or other non-clearable entries. */
        fun canDismiss(key: String): Boolean = runCatching {
            connected?.getActiveNotifications(arrayOf(key))?.any { it.key == key && it.isClearable } == true
        }.getOrDefault(false)

        private val actions = NotificationActions(
            isClearable = ::canDismiss,
            cancel = { key ->
                val service = connected ?: error("Notification listener is disconnected")
                service.cancelNotification(key)
                IslandBus.removeMessage(key)
                Inbox.remove(key)
            },
        )

        /** Android remains the authority: cancellation may be refused by system policy. */
        fun dismiss(key: String): Boolean = actions.dismiss(key)

        fun dismissAll(keys: List<String>): Int = actions.dismissAll(keys)
    }

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        postSafely(sbn)
    }

    private fun postSafely(sbn: StatusBarNotification, initial: Boolean = false) {
        runCatching { HotspotMonitor.onPosted(this, sbn) }
        // Third-party extras/icons can be malformed. One bad notification must not take down
        // the notification listener and the accessibility overlay sharing this process.
        val acceptMedia = runCatching { NotificationParser.onPosted(this, sbn, initial) }.getOrElse {
            NotifDebug.add(sbn.packageName, com.akira.island.core.tr("Не удалось прочитать уведомление", "Could not read notification"))
            true
        }
        runCatching { media?.onNotificationPosted(sbn, excludedCapture = !acceptMedia) }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification) {
        HotspotMonitor.onRemoved(sbn.key)
        runCatching { media?.onNotificationRemoved(sbn.key) }
        runCatching { NotificationParser.onRemoved(sbn.key) }
    }
}

/** Live Updates may put the remaining time or distance only in the status chip. */
internal fun Notification.statusChip(): String? = if (Build.VERSION.SDK_INT >= 36) {
    runCatching { shortCriticalText?.trim()?.takeIf { it.length in 1..100 } }.getOrNull()
} else null

object NotificationParser {
    private val icons = android.util.LruCache<String, ImageBitmap>(64)
    private val elapsedLabel = Regex("""^(?:elapsed(?: time)?|duration|recording time|время записи|длительность|тривалість|dauer|durée|duración|duração|录制时长|錄製時長|录音时长|錄音時長|录音时间|錄音時間|录屏时长|錄屏時長|已录制|已錄製)\s*[:：·]\s*""",
        RegexOption.IGNORE_CASE)
    private data class RecorderLayout(val status: String?, val elapsedMs: Long?)

    /** Returns false when this notification is excluded from all island activity routing. */
    fun onPosted(context: Context, sbn: StatusBarNotification, initial: Boolean = false): Boolean {
        if (sbn.packageName == context.packageName) return true
        val n = sbn.notification ?: return true
        val ex = n.extras ?: return true
        val isMedia = mediaNotificationEvidence(n.category,
            ex.containsKey(Notification.EXTRA_MEDIA_SESSION),
            runCatching { ex.getString(Notification.EXTRA_TEMPLATE) }.getOrNull())
        val title = ex.getCharSequence(Notification.EXTRA_TITLE)?.toString()
            ?: appLabel(context, sbn.packageName)

        val ongoing = n.flags and Notification.FLAG_ONGOING_EVENT != 0
        val foreground = n.flags and Notification.FLAG_FOREGROUND_SERVICE != 0
        val extraTexts = OneUiActivity.fields(ex, !isMedia && (ongoing || foreground))
        val standardMax = ex.getInt(Notification.EXTRA_PROGRESS_MAX, 0)
        // One UI also uses progress arcs for timers, navigation and voice recording.
        val transfer = if (GalaxyDevice.samsung && ongoing && !isMedia && standardMax <= 0 &&
            n.category == Notification.CATEGORY_PROGRESS && sbn.packageName != ClockApps.SAMSUNG &&
            !isSamsungRecorder(sbn.packageName) && !isVoiceRecorderPackage(sbn.packageName))
            OneUiActivity.progress(ex) else null
        val max = transfer?.second ?: standardMax
        val value = transfer?.first ?: ex.getInt(Notification.EXTRA_PROGRESS, 0)
        val indeterminate = transfer == null && ex.getBoolean(Notification.EXTRA_PROGRESS_INDETERMINATE, false)
        val hasProgress = !isMedia && ((value >= 0 && value < max) || (indeterminate && ongoing))
        val call = when {
            isMedia -> null
            n.category == Notification.CATEGORY_CALL -> parseCall(context, sbn, title)
            // Discord, Zoom, Teams и др. звонят без «звонковой» категории — узнаём их по кнопкам
            VoipApps.isVoip(sbn.packageName) -> parseVoip(context, sbn, title)
            else -> null
        }

        val ticking = ex.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false) && n.`when` > 0
        val chip = n.statusChip()
        val samsungRecorder = isSamsungRecorder(sbn.packageName) && (ongoing || n.flags and Notification.FLAG_FOREGROUND_SERVICE != 0)
        // Многие диктофоны дают только время/паузу. Android 14+ также допускает FGS-плашку без ongoing.
        // The recording name may contain a date/time; prefer the live status over its title.
        val recordingTexts = listOf(Notification.EXTRA_TEXT, Notification.EXTRA_SUB_TEXT, Notification.EXTRA_BIG_TEXT,
            Notification.EXTRA_INFO_TEXT, Notification.EXTRA_SUMMARY_TEXT)
            .mapNotNull { ex.getCharSequence(it)?.toString() } +
            ex.getCharSequenceArray(Notification.EXTRA_TEXT_LINES).orEmpty().map(CharSequence::toString) +
            (if (sbn.packageName == ClockApps.SAMSUNG || samsungRecorder || isVoiceRecorderPackage(sbn.packageName))
                listOfNotNull(chip) + extraTexts else emptyList())
        val expandedTitle = ex.getCharSequence(Notification.EXTRA_TITLE_BIG)?.toString().orEmpty()
        val recordingTitle = if (isRecordingLayoutStatus(title)) title else expandedTitle.takeIf(::isExplicitRecordingStatus) ?: title
        var recordingElapsed = recordingTexts.firstNotNullOfOrNull { ClockScreenParser.find(it) }
            ?: ClockScreenParser.parse(title.trim()) ?: ClockScreenParser.parse(expandedTitle.trim())
            ?: ClockScreenParser.find(recordingTitle.takeIf(::isRecordingLayoutStatus))
        val recordingActions = n.actions.orEmpty().filter { it.actionIntent != null }
        val recordingPause = recordingActions.firstOrNull { isPauseRecordingAction(it.title?.toString().orEmpty()) }?.actionIntent
        val recordingResume = recordingActions.firstOrNull { isResumeRecordingAction(it.title?.toString().orEmpty()) }?.actionIntent
        val recordingStop = recordingActions.firstOrNull { isFinishRecordingAction(sbn.packageName, it.title?.toString().orEmpty()) }?.actionIntent
        val namedRecordingAction = recordingActions.any { isSpecificRecordingAction(it.title?.toString().orEmpty()) }
        val saveAction = recordingActions.any { isSaveRecordingAction(sbn.packageName, it.title?.toString().orEmpty()) }
        fun matchRecording(texts: List<String>) = classifyRecording(sbn.packageName, recordingTitle,
            texts.joinToString("\n"), ongoing, recordingStop != null,
            hasChronometer = ticking, hasElapsedTime = recordingElapsed != null,
            hasPauseAction = recordingPause != null, hasResumeAction = recordingResume != null,
            foregroundService = n.flags and Notification.FLAG_FOREGROUND_SERVICE != 0, hasProgress = hasProgress,
            mediaNotification = isMedia, hasRecordingAction = namedRecordingAction, hasSaveAction = saveAction)
        var recording = matchRecording(recordingTexts)
        val needsRecorderLayout = !recording.recording || !ticking && recordingElapsed == null ||
            recordingPause == null && recordingResume == null
        if (call == null && needsRecorderLayout && (isVoiceRecorderPackage(sbn.packageName) || namedRecordingAction || samsungRecorder) &&
            !recording.finished && !recording.ignoreNotification) {
            // Some recorder layouts keep the live status and the timer outside the standard extras.
            val layout = readRecorderLayout(context, n)
            if (layout != null && (recording.recording || layout.status != null || namedRecordingAction)) {
                recordingElapsed = layout.elapsedMs ?: recordingElapsed
                recording = matchRecording(recordingTexts + listOfNotNull(layout.status))
            }
        }
        if (call == null && recording.ignoreNotification) {
            onRemoved(sbn.key)
            return false
        }

        val recorder = call == null && recording.recording
        if (hasProgress || sbn.key in IslandBus.progress.value) IslandBus.progress.value = IslandBus.progress.value.toMutableMap().apply {
            if (hasProgress && !recorder) {
                val detailText = (listOf(Notification.EXTRA_TEXT, Notification.EXTRA_BIG_TEXT, Notification.EXTRA_SUB_TEXT)
                    .mapNotNull { key -> ex.getCharSequence(key)?.takeIf { it.length <= 1024 }?.toString() } + listOfNotNull(chip) + extraTexts)
                    .distinct().joinToString("\n")
                put(sbn.key, ProgressInfo(sbn.key, sbn.packageName, title, icon(context, sbn.packageName), value, max, indeterminate,
                    sbn.postTime, TransferDetailsParser.parse(detailText)))
            } else {
                remove(sbn.key)
            }
        }

        // Какой канал присылает всплывающую плашку звонка или будильника — для экрана «Системные плашки»
        SystemBanners.onPosted(sbn, incomingCall = call?.incoming == true)
        // Звонящий будильник или таймер «Часов» — у него полноэкранный сигнал; остров включит экран сам,
        // даже если всплывающие плашки «Часов» выключены
        val ringing = n.category == Notification.CATEGORY_ALARM && n.fullScreenIntent != null
        if (ringing != (sbn.key in IslandBus.ringingAlarms.value)) {
            IslandBus.ringingAlarms.value = if (ringing) IslandBus.ringingAlarms.value + sbn.key else IslandBus.ringingAlarms.value - sbn.key
        }
        if (call != null || sbn.key in IslandBus.calls.value) IslandBus.calls.value = IslandBus.calls.value.toMutableMap().apply {
            if (call != null) put(sbn.key, call) else remove(sbn.key)
        }

        // Кнопки «Часов» (пауза, продолжить, сброс) — их нажимают кнопки острова
        val clock = ClockApps.isClock(context, sbn.packageName)
        val buttons = if (clock) ClockWords.buttons(n.actions) else emptyMap()
        val clockTexts = listOf(title, expandedTitle) + recordingTexts
        val clockKind = if (clock) ClockWords.kind(title) ?: ClockWords.kind(n.channelId)
            ?: clockTexts.firstNotNullOfOrNull(ClockWords::kind) else null
        val clockCandidate = clock && !ringing && call == null && !isMedia && !recorder
        val explicitCountdown = ex.getBoolean(Notification.EXTRA_CHRONOMETER_COUNT_DOWN, false)
        val wall = System.currentTimeMillis()
        val elapsed = SystemClock.elapsedRealtime()
        val deadline = if (clockCandidate) {
            clockCountdownDeadline(n.`when`, wall, clockKind, ticking, explicitCountdown, ongoing || foreground,
                sbn.packageName == ClockApps.SAMSUNG)
        } else null
        val standardClock = if (!clock) ticking else clockCandidate && (deadline != null ||
            ticking && !explicitCountdown && clockKind != ClockKind.TIMER && n.`when` <= wall)
        var clockReading = if (clockCandidate && (n.category != Notification.CATEGORY_ALARM ||
                clockKind != null || explicitCountdown)) {
            readClockNotification(clockTexts, buttons.keys, clockKind, ongoing || foreground)
        } else null
        if (standardClock && clockReading?.paused != true) clockReading = null
        var clockReadingKind = clockKind
        var customElapsedBase: Long? = null
        val samsungClock = clockCandidate && sbn.packageName == ClockApps.SAMSUNG &&
            ex.containsKey(NOW_BAR_CHRONOMETER)
        val samsungPaused = samsungClock && ClockAction.START in buttons && ClockAction.PAUSE !in buttons
        if (samsungClock || clockCandidate && !standardClock && clockReading == null) {
            for (views in customNotificationViews(context, n, samsungClock)) {
                val layoutTexts = clockTexts + views.mapNotNull(::notificationViewText)
                val layoutKind = clockKind ?: layoutTexts.firstNotNullOfOrNull(ClockWords::kind)
                val timer = if (samsungPaused) null else views.filterIsInstance<Chronometer>().firstOrNull {
                    if (it.isCountDown) it.base > elapsed else layoutKind == ClockKind.STOPWATCH && it.base in 1..elapsed
                }
                val millis = timer?.let { if (it.isCountDown) it.base - elapsed else elapsed - it.base }
                if (n.category == Notification.CATEGORY_ALARM && layoutKind == null && timer == null) continue
                val reading = readClockNotification(layoutTexts, buttons.keys, layoutKind, ongoing || foreground, millis)
                if (reading != null) {
                    clockReading = reading
                    clockReadingKind = if (timer?.isCountDown == true) ClockKind.TIMER else layoutKind
                    // One UI rounds its countdown down to whole seconds. The island rounds up.
                    customElapsedBase = timer?.let { if (samsungClock && it.isCountDown) it.base - 999 else it.base }
                    break
                }
            }
        }
        val pausedMs = clockReading?.takeIf { it.paused }?.millis?.let { reported ->
            if (samsungPaused && clockReadingKind == ClockKind.STOPWATCH) {
                val previous = IslandBus.chrono.value[sbn.key]
                val postedAt = elapsed - (wall - sbn.postTime).coerceAtLeast(0)
                samsungPausedStopwatch(reported, previous?.elapsed(sbn.postTime, postedAt))
            } else reported
        }
        val runningMs = clockReading?.takeUnless { it.paused }?.millis
        val down = when {
            recorder -> false
            clockReading != null -> clockReadingKind != ClockKind.STOPWATCH
            deadline != null -> true
            clock && clockKind == ClockKind.STOPWATCH -> false
            clock && clockKind == ClockKind.TIMER && !ex.containsKey(Notification.EXTRA_CHRONOMETER_COUNT_DOWN) -> true
            else -> explicitCountdown
        }
        // Неактивный (на паузе) таймер, который остров уже убрал, снова не показываем
        val chrono = call == null && !recording.playback && !recording.finished &&
            (recorder || !isMedia && (standardClock || pausedMs != null || runningMs != null)) &&
            !ClockControl.wasDismissed(sbn.key, pausedMs)
        if (clock && chrono && !recorder) ClockControl.reader?.onNotificationChrono(sbn.packageName, down)
        if (pausedMs != null && chrono) ClockControl.dropPausedLater(sbn.key, pausedMs)
        if (chrono || sbn.key in IslandBus.chrono.value) IslandBus.chrono.value = IslandBus.chrono.value.toMutableMap().apply {
            if (chrono) {
                val stop = if (recorder) recordingStop ?: n.contentIntent.takeIf { recording.stopOnTap } else n.actions?.firstOrNull { a ->
                    val t = a.title?.toString()?.lowercase().orEmpty()
                    isStopRecordingAction(t)
                }?.actionIntent
                val now = wall
                // Отсчёт: системный — от Notification.when; из текста — от прочитанного времени; у записи без
                // отсчёта — от времени в тексте или с момента, как появилось уведомление
                val base = when {
                    customElapsedBase != null -> now + customElapsedBase - elapsed
                    runningMs != null -> {
                        val observedAt = sbn.postTime.takeIf { it in 1..now } ?: now
                        if (down) observedAt + runningMs else observedAt - runningMs
                    }
                    recorder -> n.`when`.takeIf { ticking && it in 1..now }
                        ?: recordingElapsed?.let { now - it }
                        ?: IslandBus.chrono.value[sbn.key]?.takeIf { it.recordingKind == recording.kind }?.let { previous ->
                            if (!recording.paused && previous.pausedMs != null) now - previous.pausedMs else previous.base
                        }
                        ?: n.`when`.takeIf { it in 1..now } ?: sbn.postTime
                    else -> n.`when`
                }
                put(sbn.key, ChronoInfo(sbn.key, sbn.packageName, title, icon(context, sbn.packageName), base, down, sbn.postTime, stop,
                    pausedMs = if (recorder && recording.paused) recordingElapsed
                        ?: IslandBus.chrono.value[sbn.key]?.elapsed(now) ?: (now - base).coerceAtLeast(0) else pausedMs,
                    pause = if (recorder) recordingPause else buttons[ClockAction.PAUSE],
                    resume = if (recorder) recordingResume else buttons[ClockAction.START],
                    reset = buttons[ClockAction.RESET], recordingKind = recording.kind.takeIf { recorder }, open = n.contentIntent,
                    elapsedBase = if (clock && !recorder) customElapsedBase ?: (elapsed + base - now) else null))
            } else {
                remove(sbn.key)
            }
        }

        if (samsungPaused && !down && pausedMs != null) {
            IslandBus.chrono.value[sbn.key]?.let { ClockControl.reader?.syncSamsungPause(it) }
        }
        val live = if (call == null && !isMedia && !recorder) LiveParser.parse(context, sbn, title) else null
        val liveWasKnown = sbn.key in IslandBus.live.value
        if (live != null || liveWasKnown) IslandBus.live.value = IslandBus.live.value.toMutableMap().apply {
            if (live != null) put(sbn.key, live) else remove(sbn.key)
        }
        // Новая «живая активность» сначала показывается широкой плашкой, потом сворачивается в капсулу
        if (live != null && !liveWasKnown && !initial && SettingsRepo.current.cardLive && SettingsRepo.current.liveBanner) {
            LiveParser.postBannerLater(context, sbn.key)
        }
        // Навигатор и такси показываются своей карточкой, а не полоской прогресса или таймером
        if (live != null) {
            IslandBus.progress.value = IslandBus.progress.value - sbn.key
            IslandBus.chrono.value = IslandBus.chrono.value - sbn.key
        }

        val service = context as? NotificationListenerService
        if (!initial && service != null && !isMedia && call == null && !chrono && !hasProgress && live == null) {
            // Уведомление об оплате из банка — «Оплачено» с галочкой, а не карточка сообщения
            if (!PayMonitor.onNotification(context, sbn)) Messages.maybeShow(service, sbn, appLabel(context, sbn.packageName))
        }
        return true
    }

    private fun readRecorderLayout(context: Context, notification: Notification): RecorderLayout? {
        var status: String? = null
        var elapsed: Long? = null
        for (views in customNotificationViews(context, notification)) {
            val texts = views.mapNotNull(::notificationViewText)
            status = status ?: texts.firstOrNull(::isRecordingLayoutStatus)
            elapsed = elapsed ?: texts.firstNotNullOfOrNull { text ->
                ClockScreenParser.parse(elapsedLabel.replaceFirst(text, ""))
                    ?: ClockScreenParser.find(text.takeIf(::isRecordingLayoutStatus))
            }
            if (status != null && elapsed != null) break
        }
        return if (status != null || elapsed != null) RecorderLayout(status, elapsed) else null
    }

    private fun notificationViewText(view: View): String? =
        (view as? TextView)?.text?.toString()?.trim()?.takeIf { it.isNotEmpty() && it.length <= 160 }

    private const val NOW_BAR_CHRONOMETER = "android.ongoingActivityNoti.chronometerRemoteView"

    @Suppress("DEPRECATION")
    private fun customNotificationViews(context: Context, notification: Notification, samsungClock: Boolean = false): Sequence<List<View>> {
        val nowBar = if (samsungClock) runCatching {
            notification.extras.getParcelable<RemoteViews>(NOW_BAR_CHRONOMETER)
        }.getOrNull() else null
        return sequenceOf(nowBar, notification.bigContentView, notification.contentView, notification.headsUpContentView)
            .filterNotNull().distinct().map { layout -> runCatching {
                val pending = ArrayDeque<View>()
                pending.add(layout.apply(context, FrameLayout(context)))
                buildList {
                    repeat(64) {
                        val view = pending.removeFirstOrNull() ?: return@buildList
                        if (view.visibility != View.VISIBLE) return@repeat
                        add(view)
                        if (view is ViewGroup) {
                            for (i in 0 until minOf(view.childCount, 64 - pending.size)) pending.add(view.getChildAt(i))
                        }
                    }
                }
            }.getOrDefault(emptyList()) }
    }

    private fun parseCall(context: Context, sbn: StatusBarNotification, title: String): CallInfo? {
        val n = sbn.notification
        val ex = n.extras
        val ticking = ex.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER, false) && n.`when` > 0
        // CallStyle (Android 12+) кладёт кнопки в extras, у остальных звонилок ищем по подписи на языке телефона;
        // «Присоединиться» и «Отключиться» — у звонков в Discord и похожих приложениях
        var answer = pending(ex, "android.answerIntent")
        var decline = pending(ex, "android.declineIntent")
        var hangUp = pending(ex, "android.hangUpIntent")
        n.actions?.forEach { a ->
            when (callButton(a.title)) {
                CallButton.ANSWER -> if (answer == null) answer = a.actionIntent
                CallButton.DECLINE -> if (decline == null) decline = a.actionIntent
                CallButton.HANG_UP -> if (hangUp == null) hangUp = a.actionIntent
                null -> Unit
            }
        }
        // Идёт разговор: системный отсчёт или постоянное уведомление с кнопкой «Завершить» и без «Ответить»
        val ongoing = ticking || (n.flags and Notification.FLAG_ONGOING_EVENT != 0 && hangUp != null && answer == null)
        val incoming = !ongoing && answer != null
        if (!incoming && !ongoing) return null

        val (name, personIcon) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            @Suppress("DEPRECATION")
            val person = runCatching { ex.getParcelable<Person>(Notification.EXTRA_CALL_PERSON) }.getOrNull()
            (person?.name?.toString()?.takeIf { it.isNotBlank() } ?: title) to person?.icon
        } else {
            title to null
        }
        val avatar = runCatching {
            val icon = personIcon ?: n.getLargeIcon()
            icon?.loadDrawable(context)?.toBitmap(128, 128)?.asImageBitmap()
        }.getOrNull()
        return CallInfo(
            key = sbn.key,
            pkg = sbn.packageName,
            name = name,
            avatar = avatar,
            incoming = incoming,
            // Без системного отсчёта время разговора идёт с момента, как появилось уведомление
            base = if (ticking) n.`when` else n.`when`.takeIf { it in 1..System.currentTimeMillis() } ?: sbn.postTime,
            postTime = sbn.postTime,
            answer = answer,
            decline = decline ?: hangUp,
            hangUp = hangUp ?: decline,
            open = n.contentIntent,
        )
    }

    /**
     * Звонок в Discord, Zoom, Teams и др.: у них нет категории звонка, поэтому узнаём по кнопкам. Входящий —
     * есть «Принять» («Присоединиться») и «Отклонить»; идёт разговор — постоянное уведомление с «Отключиться»
     * («Выйти», «Завершить»).
     */
    private fun parseVoip(context: Context, sbn: StatusBarNotification, title: String): CallInfo? {
        val n = sbn.notification
        var answer: PendingIntent? = null
        var decline: PendingIntent? = null
        var hangUp: PendingIntent? = null
        n.actions?.forEach { a ->
            when (callButton(a.title)) {
                CallButton.ANSWER -> if (answer == null) answer = a.actionIntent
                CallButton.DECLINE -> if (decline == null) decline = a.actionIntent
                CallButton.HANG_UP -> if (hangUp == null) hangUp = a.actionIntent
                null -> Unit
            }
        }
        val ongoingFlag = n.flags and Notification.FLAG_ONGOING_EVENT != 0
        val incoming = answer != null && (decline != null || hangUp != null)
        val talking = !incoming && hangUp != null && ongoingFlag
        if (!incoming && !talking) return null
        val avatar = runCatching { n.getLargeIcon()?.loadDrawable(context)?.toBitmap(128, 128)?.asImageBitmap() }.getOrNull()
        val now = System.currentTimeMillis()
        return CallInfo(
            key = sbn.key,
            pkg = sbn.packageName,
            name = title.ifBlank { appLabel(context, sbn.packageName) },
            avatar = avatar,
            incoming = incoming,
            base = n.`when`.takeIf { it in 1..now } ?: sbn.postTime,
            postTime = sbn.postTime,
            answer = answer,
            decline = decline ?: hangUp,
            hangUp = hangUp ?: decline,
            open = n.contentIntent,
        )
    }

    @Suppress("DEPRECATION")
    private fun pending(ex: android.os.Bundle, key: String): PendingIntent? =
        runCatching { ex.getParcelable<PendingIntent>(key) }.getOrNull()

    fun onRemoved(key: String) {
        Messages.forget(key)
        // Прочитали в самом приложении — из «Истории уведомлений» уходит, а плашка, которую держат дольше, — тоже
        Inbox.remove(key)
        Messages.onRemoved(key)
        LiveParser.forget(key)
        ClockControl.forget(key)
        LiveDebug.forget(key)
        if (key in IslandBus.calls.value) IslandBus.calls.value = IslandBus.calls.value - key
        if (key in IslandBus.progress.value) IslandBus.progress.value = IslandBus.progress.value - key
        if (key in IslandBus.chrono.value) IslandBus.chrono.value = IslandBus.chrono.value - key
        if (key in IslandBus.live.value) IslandBus.live.value = IslandBus.live.value - key
        if (key in IslandBus.ringingAlarms.value) IslandBus.ringingAlarms.value = IslandBus.ringingAlarms.value - key
    }

    fun icon(context: Context, pkg: String): ImageBitmap? = icons.get(pkg) ?: runCatching {
        context.packageManager.getApplicationIcon(pkg).toBitmap(96, 96).asImageBitmap().also { icons.put(pkg, it) }
    }.getOrNull()

    fun appLabel(context: Context, pkg: String): String = runCatching {
        val pm = context.packageManager
        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
    }.getOrDefault(pkg)
}

/** Приложения звонков без «звонковой» категории уведомлений: звонок узнаётся по кнопкам. */
object VoipApps {
    private val known = setOf(
        "com.discord",
        "us.zoom.videomeetings",
        "com.microsoft.teams",
        "com.skype.raider",
        "com.google.android.apps.meetings",
        "com.google.android.apps.tachyon",
        "jp.naver.line.android",
        "com.viber.voip",
        "com.tencent.mm",
        "com.tencent.mobileqq",
    )

    fun isVoip(pkg: String) = pkg in known
}

/** Приложения, чьи постоянные уведомления остров показывает как «живые активности». */
object LiveApps {
    internal val chineseNav = setOf("com.autonavi.minimap", "com.baidu.BaiduMap")
    internal val chineseRide = setOf("com.sdu.didi.psnger")
    internal val chineseDelivery = setOf("com.sankuai.meituan")
    private val nav = setOf(
        "com.google.android.apps.maps",
        "ru.yandex.yandexmaps",
        "ru.yandex.yandexnavi",
        "ru.dublgis.dgismobile",
        "com.waze",
        "net.osmand",
        "net.osmand.plus",
        "com.here.app.maps",
        "cz.seznam.mapy",
        "app.organicmaps",
        "com.mapswithme.maps.pro",
    )
    private val ride = setOf(
        "ru.yandex.taxi",
        "com.yandex.go",
        "com.ubercab",
        "ee.mtakso.client",
        "ru.citymobil",
        "sinet.startup.indriver",
        "com.lyft.android",
    )
    private val delivery = setOf(
        "ru.yandex.eda",
        "ru.foodfox.client",
        "ru.samokat.app",
        "ru.instamart",
        "ru.sbermarket",
        "com.deliveryclub",
        "com.ubercab.eats",
        "ru.ozon.app.android",
        "com.wildberries.ru",
        "ru.beru.android",
    )

    fun kind(pkg: String, category: String?): LiveKind? = when {
        pkg in nav || pkg in chineseNav || category == Notification.CATEGORY_NAVIGATION -> LiveKind.NAV
        pkg in ride || pkg in chineseRide -> LiveKind.RIDE
        pkg in delivery || pkg in chineseDelivery -> LiveKind.DELIVERY
        else -> null
    }
}

/**
 * Подписи кнопок звонка на разных языках: остров смотрят во Вьетнаме, Индонезии, Таиланде, Бразилии,
 * Латинской Америке и не только — без них ответить и сбросить из острова там не получалось.
 */
internal enum class CallButton { ANSWER, DECLINE, HANG_UP }

internal fun callButton(title: CharSequence?): CallButton? {
    val text = normalizeRecognitionText(title ?: return null).trim().lowercase()
    // “拒绝接听” includes “接听”. Never bind a reject or a message action to the answer button.
    return when {
        listOf("短信", "消息", "訊息", "信息", "拒絕並", "留言", "语音信箱", "不接听", "不接聽").any { it in text } -> null
        DeclineWords.any { it in text } -> CallButton.DECLINE
        HangUpWords.any { it in text } || LeaveWords.any { it in text } -> CallButton.HANG_UP
        AnswerWords.any { it in text } || JoinWords.any { it in text } -> CallButton.ANSWER
        else -> null
    }
}

private val AnswerWords = listOf(
    "ответ", "принять", "жауап", "қабылдау", "answer", "accept", "trả lời", "nghe", "jawab", "terima", "angkat", "contestar", "responder",
    "atender", "aceptar", "aceitar", "รับสาย", "cevapla", "yanıtla", "kabul", "annehmen", "répondre", "rispondi", "accetta",
    "odbierz", "відповісти", "прийняти", "sagutin", "接听", "接聽", "接受来电", "接受來電", "응답", "応答", "받기",
)
private val DeclineWords = listOf(
    "отклон", "сброс", "қабылдамау", "бас тарту", "decline", "reject", "dismiss", "từ chối", "tolak", "rechazar", "recusar", "rejeitar", "ปฏิเสธ",
    "reddet", "ablehnen", "refuser", "rifiuta", "odrzuć", "відхилити", "tanggihan", "拒接", "拒绝", "拒絕", "拒否", "거절",
)
private val HangUpWords = listOf(
    "заверш", "положить", "hang", "end call", "kết thúc", "gác máy", "akhiri", "colgar", "finalizar", "desligar",
    "encerrar", "วางสาย", "kapat", "auflegen", "beenden", "raccrocher", "riaggancia", "zakończ", "завершити", "ibaba",
    "挂断", "掛斷", "掛線", "挂掉", "结束通话", "結束通話", "終了", "종료", "аяқтау",
)

/** «Присоединиться» к звонку (Discord и др.) — как «Принять» */
private val JoinWords = listOf("join", "присоедин", "gabung", "entrar", "participar", "қосылу", "beitreten", "rejoindre", "unirse", "加入通话", "加入通話", "加入会议", "加入會議")

/** «Отключиться», «Выйти» из звонка (Discord, Zoom и др.) — как «Завершить» */
private val LeaveWords = listOf(
    "disconnect", "leave", "отключ", "выйти", "покинуть", "putus", "keluar", "tinggalkan", "desconectar", "sair", "ажырату", "шығу",
    "trennen", "verlassen", "quitter", "salir", "退出通话", "退出通話", "离开会议", "離開會議", "断开通话", "斷開通話",
)
