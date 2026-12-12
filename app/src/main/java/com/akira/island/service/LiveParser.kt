package com.akira.island.service

import android.app.Notification
import android.content.Context
import android.graphics.Bitmap
import android.service.notification.StatusBarNotification
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.TextView
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import com.akira.island.R
import com.akira.island.core.LiveInfo
import com.akira.island.core.LiveKind
import com.akira.island.core.Notice
import com.akira.island.core.NoticeStyle
import com.akira.island.core.Turn
import com.akira.island.island.Ios
import com.akira.island.island.liveTint
import android.os.SystemClock
import com.akira.island.core.IslandBus
import com.akira.island.core.formatText
import com.akira.island.data.SettingsRepo
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

internal object NavigationUnits {
    const val DISTANCE_UNIT = "km|mi|ft|m|公里|千米|公尺|米|英里|英尺"
    const val MINUTE_UNIT = "min|分钟|分鐘|分"
    const val HOUR_UNIT = "h|小时|小時"
    private val length = Regex("""^(\d+(?:[.,]\d+)?)\s?($DISTANCE_UNIT)\.?$""", RegexOption.IGNORE_CASE)

    fun meters(text: String): Double {
        val (number, unit) = length.matchEntire(normalizeRecognitionText(text).trim())?.destructured ?: return -1.0
        val value = number.replace(',', '.').toDoubleOrNull() ?: return -1.0
        return when (unit.lowercase()) {
            "km", "公里", "千米" -> value * 1000
            "mi", "英里" -> value * 1609
            "ft", "英尺" -> value * 0.3048
            else -> value
        }
    }
}

/**
 * Разбор постоянных уведомлений навигаторов, такси и доставки. Кроме обычных полей берётся то, что
 * приложение рисует своей раскладкой (RemoteViews): у Яндекс Навигатора расстояние и время часто
 * лежат только там, а в заголовке — одно «Навигатор запущен».
 */
object LiveParser {
    /** Что нашлось в раскладке уведомления: тексты по порядку и маленькая картинка (значок манёвра). */
    private class Remote(val texts: List<String>, val image: Bitmap?, val note: String)

    private val distance = Regex("""(?<![\d.,])\d{1,4}(?:[.,]\d{1,2})?\s?(?:(?:km|mi|ft|m)\.?(?!\p{L})|公里|千米|公尺|米|英里|英尺)""", RegexOption.IGNORE_CASE)
    private val clock = Regex("""(?<![\d:])\d{1,2}:\d{2}(?![\d:])""")
    private val minutes = Regex("""\b\d{1,3}\s?(?:min|h)\b|(?<!\d)\d{1,3}\s?(?:小时|小時)(?:\s?\d{1,2}\s?(?:分钟|分鐘|分))?|(?<!\d)\d{1,3}\s?(?:分钟|分鐘|分)""", RegexOption.IGNORE_CASE)
    private val rideStatus = Regex("司机已接单|司機已接單|司机已到达|司機已抵達|司机正在|司機正在|等待上车|等待上車|行程进行中|行程進行中|即将上车|即將上車")
    private val deliveryStatus = Regex("商家已接单|商家已接單|骑手已接单|騎手已接單|骑手正在|騎手正在|配送中|正在配送|正在送达|正在送達|订单已送达|訂單已送達|外送中")

    fun parse(context: Context, sbn: StatusBarNotification, fallbackTitle: String): LiveInfo? {
        val n = sbn.notification
        val ex = n.extras
        val kind = LiveApps.kind(sbn.packageName, n.category) ?: return null
        val head = ex.getCharSequence(Notification.EXTRA_TITLE)?.toString()?.trim().orEmpty()
        val text = ex.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.trim().orEmpty()
        val big = ex.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()?.trim().orEmpty()
        val sub = (ex.getCharSequence(Notification.EXTRA_SUB_TEXT) ?: ex.getCharSequence(Notification.EXTRA_INFO_TEXT))
            ?.toString()?.trim().orEmpty()
        val fields = (listOfNotNull(head, text, big, sub, n.statusChip()) + OneUiActivity.fields(ex, sbn.isOngoing) +
            ex.getCharSequenceArray(Notification.EXTRA_TEXT_LINES).orEmpty().take(6).map { it.take(512).toString() })
            .filter(String::isNotBlank).distinct()
        // Собрать чужую раскладку — дорого, а обычные уведомления (акции, «заказ доставлен») её не требуют
        val remote = if (!sbn.isOngoing) {
            Remote(emptyList(), null, "未解析：这不是持续通知")
        } else if (findDistance(fields) != null && findEta(fields) != null) {
            Remote(emptyList(), null, "未解析：距离和时间已在通知字段中")
        } else {
            remoteFor(context, sbn.key, n)
        }
        LiveDebug.record(context, sbn, head, text, big, sub, remote.texts, remote.note)
        if (!sbn.isOngoing) return null
        if (fields.isEmpty() && remote.texts.isEmpty()) return null

        val all = fields + remote.texts
        val hint = instructionOf(all)
        val tripDistance = findDistance(all)
        val eta = findEta(all)
        if (!acceptsLiveText(sbn.packageName, kind, n.category == Notification.CATEGORY_NAVIGATION,
                all, hint, tripDistance, eta)) return null
        val turn = hint?.let { detectTurn(listOf(it)) }
        val art = if (turn == null) {
            runCatching { n.getLargeIcon()?.loadDrawable(context)?.toBitmap(128, 128) }.getOrNull() ?: remote.image
        } else {
            null
        }
        val instruction = hint ?: all
            .firstOrNull { it.isNotBlank() && it != head && it.length > 8 && distance.matchEntire(it.trim()) == null }
            .orEmpty()
        return LiveInfo(
            key = sbn.key,
            pkg = sbn.packageName,
            kind = kind,
            title = head.ifEmpty { fallbackTitle },
            text = instruction,
            sub = sub,
            icon = NotificationParser.icon(context, sbn.packageName),
            art = art?.asImageBitmap(),
            postTime = sbn.postTime,
            open = n.contentIntent,
            distance = tripDistance,
            eta = eta,
            turn = turn,
        )
    }

    internal fun acceptsLiveText(pkg: String, kind: LiveKind, navigationCategory: Boolean,
        texts: List<String>, instruction: String?, distance: String?, eta: String?): Boolean = when (pkg) {
        in LiveApps.chineseNav -> navigationCategory || instruction != null || distance != null && eta != null
        in LiveApps.chineseRide -> kind == LiveKind.RIDE && texts.any(rideStatus::containsMatchIn)
        in LiveApps.chineseDelivery -> kind == LiveKind.DELIVERY && texts.any(deliveryStatus::containsMatchIn)
        else -> true
    }

    private val lastBanner = HashMap<String, Long>()

    /** Показать широкую плашку, но не чаще раза в минуту для одного приложения. */
    fun postBanner(context: Context, l: LiveInfo) {
        if (!SettingsRepo.current.cardLive || !SettingsRepo.current.liveBanner) return
        val now = SystemClock.elapsedRealtime()
        if (now - (lastBanner[l.pkg] ?: -120_000L) < 60_000) return
        lastBanner[l.pkg] = now
        IslandBus.post(banner(context, l))
    }

    /**
     * Новая активность из уведомления: плашку показываем через полторы секунды — за это время остров
     * успевает прочитать экран навигатора, и на плашке уже есть расстояние и стрелка.
     */
    fun postBannerLater(context: Context, key: String) {
        IslandBus.scope.launch {
            delay(1600)
            val l = IslandBus.live.value[key] ?: return@launch
            postBanner(context, NavScreen.merge(l, NavScreen.data.value[l.pkg]))
        }
    }

    /** Широкая плашка при запуске: iPhone показывает новую «живую активность» развёрнутой, потом сворачивает. */
    fun banner(context: Context, l: LiveInfo): Notice = Notice(
        title = l.title,
        icon = Ios.load(context, R.drawable.ios_navigate),
        tint = liveTint(l.kind),
        style = NoticeStyle.LIVE,
        live = l,
        extraMs = 2_000,
    )

    /** «300 м», «3,7 км» — сначала короткие подписи, где расстояние стоит отдельно, потом любое упоминание. */
    internal fun findDistance(texts: List<String>): String? {
        val cleaned = texts.map { normalizeRecognitionText(it).trim() }.filter { it.isNotEmpty() }
        cleaned.firstOrNull { it.length <= 12 && distance.matchEntire(it) != null }?.let { return normalize(it) }
        for (t in cleaned) distance.find(t)?.let { return normalize(it.value) }
        return null
    }

    private fun normalize(s: String) = units(s.trim().trimEnd('.').replace(Regex("""\s+"""), " "))

    private val englishUnit = Regex("""(\d+(?:[.,]\d+)?)\s?(km|mi|ft|min|h|m)\.?(?![a-z])""", RegexOption.IGNORE_CASE)

    /** 英文导航单位仅在展示时转换，保留数值和街道原文。 */
    fun units(s: String): String = englishUnit.replace(s) { match ->
        val (number, unit) = match.destructured
        val label = when (unit.lowercase()) {
            "km" -> "公里"
            "mi" -> "英里"
            "ft" -> "英尺"
            "min" -> "分钟"
            "h" -> "小时"
            else -> "米"
        }
        number.replace(',', '.') + label
    }

    internal fun findEta(texts: List<String>): String? {
        val joined = normalizeRecognitionText(texts.joinToString(" "))
        val time = clock.find(joined)?.value
        val min = minutes.find(joined)?.value
        return listOfNotNull(time?.let { formatText("预计 {0} 到达", it) }, min?.replace(Regex("""\s+"""), " ")?.let(::units))
            .takeIf { it.isNotEmpty() }?.joinToString(" · ")
    }

    private val maneuverWords = listOf(
        "turn", "keep", "exit", "u-turn", "continue",
    )
    private val chineseManeuvers = listOf("左转", "左轉", "右转", "右轉", "向左", "向右", "靠左", "靠右", "左侧", "左側", "右侧", "右側", "掉头", "掉頭", "调头", "調頭", "迴轉", "直行", "直走", "驶出", "駛出", "驶入", "駛入", "进入匝道", "進入匝道")
    private val notInstruction = listOf("step by step", "previous step", "next step", "上一步", "下一步", "上一个路口", "下一個路口")

    /** Подсказка навигатора: «Через 300 м поверните направо на Тверскую», «Держитесь левее», «Съезд 2». */
    internal fun instructionOf(texts: List<String>): String? = texts.map { it.trim() }.firstOrNull { t ->
        val l = t.lowercase()
        t.length <= 90 && (chineseManeuvers.any { it in l } || t.length >= 6 && maneuverWords.any { it in l }) &&
            notInstruction.none { it in l }
    }

    /** Куда поворачивать, по тексту подсказки или описанию значка манёвра. */
    internal fun detectTurn(texts: List<String>): Turn? {
        val t = texts.joinToString(" ").lowercase()
        return when {
            listOf("u-turn", "uturn", "make a u", "掉头", "掉頭", "调头", "調頭", "迴轉").any { it in t } -> Turn.UTURN
            listOf("left", "左转", "左轉", "向左", "靠左", "左侧", "左側").any { it in t } -> Turn.LEFT
            listOf("right", "右转", "右轉", "向右", "靠右", "右侧", "右側").any { it in t } -> Turn.RIGHT
            listOf("straight", "continue", "直行", "直走").any { it in t } -> Turn.STRAIGHT
            else -> null
        }
    }

    /** Раскладка, которую приложение рисует само: достаём тексты и описания картинок по порядку. */
    @Suppress("DEPRECATION")
    /** Последняя разобранная раскладка по ключу уведомления и когда её разобрали */
    private val remoteCache = HashMap<String, Pair<Long, Remote>>()

    /**
     * Навигатор обновляет уведомление каждую секунду, а собрать его раскладку — это создать целое дерево
     * View. Поэтому разбираем её не чаще раза в 2 секунды, а при погашенном экране берём прошлую.
     */
    private fun remoteFor(context: Context, key: String, n: Notification): Remote {
        val now = SystemClock.elapsedRealtime()
        val cached = remoteCache[key]
        if (cached != null && (now - cached.first < 2000 || !IslandBus.screenOn.value)) return cached.second
        return remoteViews(context, n).also { remoteCache[key] = now to it }
    }

    fun forget(key: String) {
        remoteCache.remove(key)
    }

    private fun remoteViews(context: Context, n: Notification): Remote {
        val rv = n.bigContentView ?: n.contentView ?: n.headsUpContentView
            ?: return Remote(emptyList(), null, "没有自定义布局")
        return runCatching {
            val root = rv.apply(context, FrameLayout(context))
            val texts = mutableListOf<String>()
            var image: Bitmap? = null
            fun walk(v: View) {
                when (v) {
                    is TextView -> v.text?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let(texts::add)
                    is ImageView -> {
                        v.contentDescription?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let(texts::add)
                        val d = v.drawable
                        if (image == null && d != null && d.intrinsicWidth in 1..220) image = d.toBitmap(96, 96)
                    }
                }
                if (v is ViewGroup) for (i in 0 until v.childCount) walk(v.getChildAt(i))
            }
            walk(root)
            Remote(texts, image, formatText("自定义布局，文本：{0}", texts.size))
        }.getOrElse {
            Remote(emptyList(), null, formatText("无法读取布局：{0}", it.javaClass.simpleName))
        }
    }
}

/**
 * Что остров видит в уведомлениях навигаторов, такси и доставки. Если у вашего приложения расстояние
 * не показывается, этот текст (О приложении → Диагностика навигации) покажет, что именно оно присылает.
 */
object LiveDebug {
    val dumps = MutableStateFlow<Map<String, String>>(emptyMap())

    fun record(
        context: Context,
        sbn: StatusBarNotification,
        title: String,
        text: String,
        bigText: String,
        sub: String,
        remote: List<String>,
        remoteNote: String,
    ) {
        val n = sbn.notification
        val body = buildString {
            appendLine(NotificationParser.appLabel(context, sbn.packageName) + " (" + sbn.packageName + ")")
            val category = n.category ?: "—"
            appendLine(formatText("持续通知：{0}，分类：{1}", sbn.isOngoing, category))
            appendLine("标题：" + title.ifEmpty { "—" })
            appendLine("正文：" + text.ifEmpty { "—" })
            if (bigText.isNotEmpty() && bigText != text) appendLine("长文本：" + bigText)
            appendLine("副标题：" + sub.ifEmpty { "—" })
            appendLine("布局：" + remoteNote)
            remote.forEachIndexed { i, t -> appendLine("  [$i] $t") }
            append("按钮：" + (n.actions?.joinToString { it.title?.toString().orEmpty() } ?: "—"))
        }
        put(sbn.key, body)
    }

    /** Уведомление убрали — его разбор больше не нужен. */
    fun forget(key: String) {
        if (key in dumps.value) dumps.value = dumps.value - key
    }

    /** Храним только последние записи: приложения доставки присылают много обычных уведомлений. */
    private fun put(key: String, body: String) {
        val next = (dumps.value - key) + (key to body)
        dumps.value = if (next.size > MAX_DUMPS) next.entries.drop(next.size - MAX_DUMPS).associate { it.toPair() } else next
    }

    private const val MAX_DUMPS = 20

    /** Подписи экрана навигатора — чтобы было видно, откуда остров берёт расстояние. */
    fun recordScreen(context: Context, pkg: String, items: List<ScreenItem>, r: NavScreenParser.Result) {
        val body = buildString {
            appendLine("屏幕：" + NotificationParser.appLabel(context, pkg) + " (" + pkg + ")")
            val dist = r.distance ?: "—"
            val street = r.street ?: "—"
            val eta = r.eta ?: "—"
            val turn = r.turn?.toString() ?: "来自图片"
            appendLine(formatText("已识别：距离 {0}、街道 {1}、到达时间 {2}、转向 {3}", dist, street, eta, turn,
            ))
            items.filter { it.text.isNotEmpty() }.sortedWith(compareBy({ it.top }, { it.left })).take(40).forEach {
                appendLine("  «${it.text}» ${it.left},${it.top}–${it.right},${it.bottom}")
            }
        }.trimEnd()
        val key = "screen:$pkg"
        if (dumps.value[key] != body) put(key, body)
    }
}
