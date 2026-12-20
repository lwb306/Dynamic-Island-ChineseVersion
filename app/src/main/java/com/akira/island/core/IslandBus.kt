package com.akira.island.core

import android.os.SystemClock
import android.view.Display
import com.akira.island.data.SettingsRepo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Общее состояние острова. Службы пишут сюда, капсула и приложение читают.
 * Всё живёт в одном процессе, поэтому хватает обычного синглтона.
 */
object IslandBus {
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    val serviceRunning = MutableStateFlow(false)
    val expanded = MutableStateFlow(false)
    /** id активности, которую пользователь выбрал (например, кликом по пузырю) */
    val focus = MutableStateFlow<String?>(null)
    val pinnedActivity = MutableStateFlow<String?>(null)

    val media = MutableStateFlow<MediaInfo?>(null)
    internal val overlayVisible = MutableStateFlow(false)
    val lyrics = MutableStateFlow<Lyrics?>(null)
    /** Как идёт поиск текста для трека с ключом first */
    val lyricsStatus = MutableStateFlow<Pair<String, LyricsStatus>?>(null)
    val progress = MutableStateFlow<Map<String, ProgressInfo>>(emptyMap())
    val chrono = MutableStateFlow<Map<String, ChronoInfo>>(emptyMap())
    val calls = MutableStateFlow<Map<String, CallInfo>>(emptyMap())
    /** Входящий звонок смахнули — в острове его нет, пока он не закончится или не станет разговором */
    val callHidden = MutableStateFlow(false)
    /** Что может сделать только сама служба спец. возможностей; без службы команда теряется */
    val commands = MutableSharedFlow<ServiceCommand>(extraBufferCapacity = 4)
    val live = MutableStateFlow<Map<String, LiveInfo>>(emptyMap())
    /** Экран оплаты телефоном на виду — «Оплата · К терминалу», пока не заплатили или не ушли (PayMonitor) */
    val payReady = MutableStateFlow<PayReady?>(null)
    /** Ближайший будильник любого приложения «Часы» */
    val nextAlarm = MutableStateFlow<AlarmInfo?>(null)
    /** Звонящие будильники и таймеры других приложений («Часы»): ключи их уведомлений */
    val ringingAlarms = MutableStateFlow<Set<String>>(emptySet())
    val torch = MutableStateFlow(TorchState())
    val timer = MutableStateFlow<TimerState?>(null)
    val stopwatch = MutableStateFlow<StopwatchState?>(null)
    val notice = MutableStateFlow<Notice?>(null)
    /** User expanded the compact notification to read it inside the island. */
    val messageDetail = MutableStateFlow(false)
    /** «История уведомлений»: показанные сообщения, которые ещё ждут в острове */
    val inbox = MutableStateFlow<List<InboxItem>>(emptyList())
    /** Идёт ввод ответа на уведомление: окну острова нужен фокус, чтобы показать клавиатуру */
    val reply = MutableStateFlow<ReplyState?>(null)
    /** Обе оси наклона от -1 до 1, в координатах острова. */
    val glassTilt = MutableStateFlow(GlassTilt.Zero)
    /** До какого момента (elapsedRealtime) показывать пример активности — пока двигают ползунок ширины */
    val widthPreviewUntil = MutableStateFlow(0L)
    /** Человек читает или отвечает — уведомление не убирается по таймеру */
    val noticeHold = MutableStateFlow(false)
    val battery = MutableStateFlow(BatteryInfo())
    internal val chargingPulse = MutableStateFlow<ChargingPulse?>(null)
    /** Режим звука (AudioManager.RINGER_MODE_*) и «Не беспокоить» — для кнопок раскрытого острова */
    val ringer = MutableStateFlow(2)
    val dnd = MutableStateFlow(false)
    val foregroundPackage = MutableStateFlow<String?>(null)
    /** Expanded notification shade/quick settings detected by the accessibility service. */
    val shadeOpen = MutableStateFlow(false)
    val landscape = MutableStateFlow(false)
    /** Поворот экрана для острова «У камеры»: −90 — камера слева, 90 — справа, 0 — портрет */
    val displayRotation = MutableStateFlow(0)
    /** На сколько градусов повёрнут остров в своём окне сейчас (0 — как обычно, сверху) */
    val contentRotation = MutableStateFlow(0)
    /** Вне часов «По расписанию» остров не показывается */
    val offSchedule = MutableStateFlow(false)
    /** Экран включён. Пока он погашен, датчик наклона и чтение экрана навигатора не работают — бережём батарею */
    val screenOn = MutableStateFlow(true)
    internal val displayState = MutableStateFlow(Display.STATE_UNKNOWN)
    internal val screenWakeRevision = MutableStateFlow(0L)
    /** Включено энергосбережение Android — с «Экономией заряда» остров без живых эффектов */
    val powerSave = MutableStateFlow(false)
    /** Телефон заблокирован PIN-кодом, графическим ключом или паролем: тексты сообщений и кнопки скрыты */
    val locked = MutableStateFlow(false)
    /** На экране — экран блокировки (с PIN-кодом или без): в капсуле замок, если он включён в «Событиях» */
    val keyguard = MutableStateFlow(false)
    /** Открыт экран «Размер и положение»: остров красный, чтобы подогнать его под камеру */
    val calibrating = MutableStateFlow(false)
    /** Играет та самая песня — остров празднует (пасхалка, Egg.kt) */
    val egg = MutableStateFlow(false)
    /** Последнее касание раскрытого острова — чтобы не сворачивать его из-под пальца */
    @Volatile
    var lastTouch = 0L

    private val queue = NoticeQueue()

    init {
        scope.launch {
            while (true) {
                val queued = queue.next()
                val n = queued.notice
                val s = SettingsRepo.current
                // «Задержка появления»; подтверждения того, что вы только что сделали (отправлено, оплачено), — сразу
                if (s.noticeDelayMs > 0 && n.style != NoticeStyle.SENT && n.style != NoticeStyle.PAY_DONE) delay(s.noticeDelayMs.toLong())
                if (!queue.consume(queued)) continue
                messageDetail.value = false
                noticeHold.value = false
                notice.value = n
                val message = n.style == NoticeStyle.MESSAGE
                val duration = if (message && s.messageSeconds > 0) s.messageSeconds * 1000L else s.noticeDurationMs + n.extraMs
                // Уведомление уходит по времени или раньше, если его смахнули кликом
                withTimeoutOrNull(duration) { notice.first { it?.id != n.id } }
                // «Пока не смахнёте»: плашка ждёт, пока её не уберут; пришло следующее событие — уступает ему
                if (message && s.messageSeconds < 0 && notice.value?.id == n.id) {
                    combine(notice, queue.hasPending) { cur, waiting -> cur?.id != n.id || waiting }.first { it }
                }
                // Пока отвечают или листают переписку, карточка остаётся; потом ещё чуть-чуть
                while (notice.value?.id == n.id && noticeHold.value) {
                    combine(notice, noticeHold) { current, holding -> current?.id != n.id || !holding }.first { it }
                    if (notice.value?.id != n.id) break
                    val changed = withTimeoutOrNull(1500) {
                        combine(notice, noticeHold) { current, holding -> current?.id != n.id || holding }.first { it }
                    }
                    if (changed == null) break
                }
                if (notice.value?.id == n.id) notice.value = null
                // Короткая пауза между плашками, чтобы они не слипались, — но без заметного ожидания
                delay(110)
            }
        }
    }

    internal fun showChargingPulse(battery: BatteryInfo) {
        val duration = SettingsRepo.current.noticeDurationMs.coerceIn(1_500, 10_000)
        val pulse = ChargingPulse(battery.copy(charging = true), SystemClock.elapsedRealtime(), duration)
        chargingPulse.value = pulse
        scope.launch {
            delay(duration.toLong())
            chargingPulse.compareAndSet(pulse, null)
        }
    }

    fun post(n: Notice) = queue.post(n)

    /** 仅上滑时批量收起。过期手势不影响下一条消息，后续新消息正常入队。 */
    internal fun hideOnSwipeUp(current: Notice): Boolean {
        if (!hideNotice(current)) return false
        queue.hideQueuedFrom(current)
        return true
    }

    /** Close just this presentation, retaining the notification, history and any queued messages. */
    internal fun hideNotice(current: Notice): Boolean {
        if (!notice.compareAndSet(current, null)) return false
        messageDetail.value = false
        noticeHold.value = false
        if (reply.value?.noticeId == current.id) reply.value = null
        return true
    }

    /** Invalidate queued copies too, so a notification dismissed in the shade cannot reappear later. */
    fun removeMessage(key: String) {
        queue.removeMessage(key)
        notice.value?.takeIf { it.message?.key == key }?.let { hideNotice(it) }
    }
}

/** Команды службе: скриншот без острова, блокировка, выключение и прокрутка по явному жесту. */
enum class ServiceCommand { SCREENSHOT, LOCK, TURN_OFF, SCROLL_TOP }
