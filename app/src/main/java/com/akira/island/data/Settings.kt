package com.akira.island.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonObject

/** Сколько раз в секунду рисуются живые украшения: эквалайзер, светящаяся точка. 0 — с частотой экрана */
@Serializable
enum class FxRate(val fps: Int, val title: String) {
    ECO(30, "30 帧/秒 · 更省电"),
    SMOOTH(60, "60 帧/秒 · 更流畅"),
    MAX(0, "跟随屏幕刷新率，最高 120 帧/秒"),
}

/** Что видно о песне в свёрнутом острове, кроме обложки и полосок. */
@Serializable
enum class CompactTrackInfo(val title: String) {
    NONE("仅显示封面"),
    TITLE("标题"),
    TITLE_ARTIST("歌名和歌手"),
}

/** Какой «винил» у обложки: вращается сама обложка или рисуется настоящая пластинка. */
@Serializable
enum class VinylStyle(val title: String) {
    CLASSIC("旋转封面"),
    RECORD("黑胶唱片"),
}

/** Как выглядит раскрытый плеер. */
@Serializable
enum class PlayerStyle(val title: String) {
    IOS("iPhone 风格"),
    WAVES("波浪"),
}

/** Материал острова: обычная заливка, матовое стекло (размытие без бликов) или Liquid Glass. */
@Serializable
enum class IslandMaterial(val title: String) {
    PLAIN("纯色填充"),
    FROSTED("磨砂玻璃"),
    GLASS("液态玻璃"),
}

@Serializable
enum class ExpandStyle(val title: String) {
    FRUIT("果冻动画"),
    SPRING("弹簧"),
    @SerialName("SMOOTH")
    SOFT("柔和展开"),
    HYPEROS("快速展开（HyperOS）"),
    INSTANT("无动画"),
}

@Serializable
enum class Elasticity(val title: String, val damping: Float) {
    NONE("无回弹", 1f),
    LOW("轻微回弹", 0.8f),
    MEDIUM("中等回弹", 0.62f),
    HIGH("强回弹", 0.48f),
}

@Serializable
enum class TapAction(val title: String) {
    EXPAND("展开胶囊"),
    OPEN_APP("打开应用"),
    PLAY_PAUSE("播放或暂停"),
    NEXT_TRACK("下一首"),
    SCREENSHOT("截取不含灵动岛的屏幕截图"),
    NOTHING("无操作"),
    DISMISS_NOTIFICATION("清除通知"),
    SCROLL_TOP("滚动到顶部"),
}

/** Кнопки раскрытого пустого острова. Подпись на кнопке короче, чем в настройках */
@Serializable
enum class QuickAction(val title: String, val short: String) {
    TIMER("计时器", "计时器"),
    STOPWATCH("秒表", "秒表"),
    FLASHLIGHT("手电筒", "手电筒"),
    SCREENSHOT("截取不含灵动岛的屏幕截图", "截屏"),
    CAMERA("摄像头", "摄像头"),
    LOCK("锁定屏幕", "锁定"),
    RINGER("声音模式", "声音"),
    DND("勿扰模式", "勿扰模式"),
}

/** Откуда берётся цвет кнопок «Ответить», «Пометить прочитанным» и отправки в карточке уведомления. */
@Serializable
enum class AccentMode(val title: String, val hint: String) {
    DEFAULT("淡紫色", "应用颜色"),
    SYSTEM("系统", "取自 Android 12 及以上版本的壁纸配色（Material You）"),
    ADAPTIVE("使用头像颜色", "使用头像或应用图标的颜色"),
    CUSTOM("自定义", "从调色板中任选颜色"),
}

/** С какой стороны от капсулы кружок второй активности. */
@Serializable
enum class BubbleSide(val title: String) {
    RIGHT("在右侧"),
    LEFT("在左侧"),
}

/** Как выглядит уведомление приложения: большая карточка или маленькая пилюля у камеры. */
@Serializable
enum class MessageStyle(val title: String, val hint: String) {
    CARD("卡片", "灵动岛从屏幕顶部展开，显示头像、文字和按钮"),
    PILL("胶囊", "显示名称和一行消息，点按可展开详情"),
    ICON("紧凑计数", "仅显示应用图标和消息数量，点按即可阅读。"),
}

/** Шрифт текста в острове. */
@Serializable
enum class IslandFont(val title: String) {
    INTER("Inter · 类似 iPhone 的字体"),
    SYSTEM("系统字体"),
    CUSTOM("自定义字体文件"),
}

/** Остров на экране блокировки. */
@Serializable
enum class LockScreenMode(val title: String) {
    SHOW("显示"),
    HIDE("解锁前隐藏"),
}

/** Остров в альбомной ориентации (игры, видео). */
@Serializable
enum class LandscapeMode(val title: String, val hint: String) {
    HIDE("隐藏", "在游戏和视频中隐藏"),
    CAMERA("摄像头旁",
        "旋转手机时，灵动岛保持在摄像头上方"),
    TOP("顶部居中", "在屏幕顶部边缘居中显示"),
}

/** Правило для уведомлений одного приложения. */
@Serializable
enum class AppRule { ALWAYS, NEVER }

@Serializable
enum class MessageIconMode(val title: String) {
    DEFAULT("头像"), APP("应用图标"), NONE("无图标")
}

@Serializable
enum class MessageIconPosition(val title: String) {
    LEFT("在左侧"),
    CENTER("在摄像头下方居中"),
    RIGHT("在右侧"),
}

@Serializable
data class IslandSettings(
    val enabled: Boolean = true,

    // Динамические карточки
    val cardMedia: Boolean = true,
    val cardTorch: Boolean = true,
    val cardProgress: Boolean = true,
    val showNetworkRate: Boolean = false,
    val cardTimer: Boolean = true,
    val cardRecording: Boolean = true,
    val cardCharging: Boolean = true,
    val cardCall: Boolean = true,
    val cardMessages: Boolean = true,
    /** Кнопки «Ответить» и «Пометить прочитанным» в карточке уведомления */
    val msgActions: Boolean = true,
    /** Навигация, такси и доставка — «живые активности» из постоянных уведомлений */
    val cardLive: Boolean = true,
    /** Будильник: за 12 часов до него — время подъёма и сколько осталось спать */
    val cardAlarm: Boolean = true,
    /** Кнопки острова для таймера «Часов» нажимают кнопки самих «Часов» (без уведомлений — открывая их на миг) */
    val clockAutoTap: Boolean = true,
    /** «Поставь таймер» от помощника и виджетов можно отдать острову */
    val timerFromAssistant: Boolean = true,
    /** Звонит таймер, будильник или входящий вызов — остров включает экран и не даёт ему погаснуть */
    val wakeForAlerts: Boolean = true,
    /** Особые песни остров встречает эффектами в такт музыке */
    val easterEggs: Boolean = true,

    // События
    val evCharging: Boolean = true,
    val evLowBattery: Boolean = true,
    val evWifi: Boolean = true,
    val evHeadset: Boolean = true,
    val evAirplane: Boolean = true,
    val evRinger: Boolean = true,
    val evBrightness: Boolean = true,
    val evUsb: Boolean = true,
    val evUnlock: Boolean = false,
    /** Optional, verified face unlock only. Never falls back to a generic unlock event. */
    val faceUnlockOnly: Boolean = false,
    /** На экране блокировки в капсуле замок; после разблокировки он уходит */
    val evLock: Boolean = true,
    val evDnd: Boolean = true,
    /** Экран оплаты телефоном (T-Pay, SberPay, Mir Pay, Google Кошелёк…) — «Оплата · К терминалу» */
    val evPayReady: Boolean = true,
    /** «К терминалу» сразу при открытии банка или кошелька, а не только на экране оплаты телефоном */
    val payHintOnOpen: Boolean = false,
    /** Пришло уведомление об оплате — «Оплачено» с галочкой */
    val evPaySuccess: Boolean = true,
    /** Поставили будильник — плашка со временем подъёма */
    val evAlarmSet: Boolean = true,

    // Размер и положение, dp. Камера Android меньше, чем у iPhone (там капсула 126×37), поэтому и остров
    // по умолчанию меньше; ширина и высота настраиваются в «Положении и размере»
    val width: Int = 104,
    val height: Int = 31,
    val offsetX: Int = 0,
    val offsetY: Int = 11,
    /** Independent edge trim for waterdrop cutouts; old notch placements retain their zero offset. */
    val notchOffsetY: Int = 0,
    /**
     * «Как вырез»: остров прилегает к верхнему краю экрана, верх у него прямой — для телефонов с каплей
     * (waterdrop): капсула закрывает вырез и растёт из него вниз. Отступ сверху тогда не нужен.
     */
    val notch: Boolean = false,
    /** Свободное место над камерой посередине капсулы, куда не заходит содержимое */
    val cameraGap: Int = 34,
    /** Насколько капсула с активностью (музыка, таймер, зарядка) толще пустой */
    val activeExtra: Int = 6,
    /** На сколько свёрнутая капсула с активностью (навигатор, фонарик, музыка) шире спокойной; 0 — такая же */
    val activeWidth: Int = 40,
    // Нет в старых настройках → 1, тогда размеры переносятся на новые
    val layoutVersion: Int = 1,

    // Цвета
    val color: Long = 0xFF000000,
    val outline: Boolean = false,
    val outlineColor: Long = 0xFF3A3A40,
    val outlineWidth: Float = 1f,
    val outlineFromArt: Boolean = true,
    val shadow: Boolean = false,

    // Цвет кнопок в карточке уведомления
    val accentMode: AccentMode = AccentMode.DEFAULT,
    val accentColor: Long = 0xFF0A84FF,
    val textColorEnabled: Boolean = false,
    val textColor: Long = 0xFFFFFFFF,

    // Обновления из GitHub Releases
    val autoUpdateCheck: Boolean = true,
    /** Версия, от которой отказались, — про неё больше не напоминаем */
    val skippedVersion: String = "",
    /** Версия, для которой уже показали «Что нового» */
    val lastSeenVersion: String = "",
    val lastUpdateCheck: Long = 0,
    /** Какую версию остров уже видел: после обновления он один раз показывает «Обновлено» */
    val islandVersion: String = "",

    // Liquid Glass: полупрозрачное стекло с бликами вместо чёрной заливки. По умолчанию выключено
    val liquidGlass: Boolean = false,
    val frostedGlass: Boolean = false,
    val glassOpacity: Int = 68,
    val glassBlurStrength: Int = 50,
    val backdropBlur: Boolean = false,

    // Анимации
    val expandStyle: ExpandStyle = ExpandStyle.FRUIT,
    val durationPercent: Int = 35,
    /**
     * «Жидкое раскрытие» («Оформление»): содержимое растёт вместе с островом и проявляется из размытия.
     * Длительность и упругость те же, что без него. Выключено — прежнее перетекание
     */
    val liquidExpand: Boolean = true,
    /** Слабая упругость: с сильной остров, как писали в комментариях, слишком «прыгает» */
    val elasticity: Elasticity = Elasticity.LOW,
    val reduceEffects: Boolean = false,
    val haptics: Boolean = true,

    // Эффекты — каждый можно выключить отдельно; «Уменьшить эффекты» выключает их все
    /** Содержимое острова перетекает с размытием (Android 12+) */
    val fxBlur: Boolean = true,
    /** Полоски эквалайзера пляшут под музыку; выключено — стоят ровно, так экономнее */
    val fxEqualizer: Boolean = true,
    /** Загружать метки ударов из каталога для текущей записи. */
    val trackRhythmEqualizer: Boolean = false,
    /** Частота кадров эквалайзера и свечения: 60 — плавно и вдвое легче, чем 120 у экрана */
    val fxRate: FxRate = FxRate.SMOOTH,
    /** Мягкое свечение цвета обложки вокруг острова, пока играет музыка */
    val fxGlow: Boolean = false,
    val glowStrength: Int = 50,
    val glowSpread: Int = 10,
    val glowSoftness: Int = 50,
    val glowPulse: Boolean = false,
    val glowCustomColor: Boolean = false,
    val glowAmbient: Boolean = false,
    val glowColor: Long = 0xFFBF5AF2,
    val glowBalance: Boolean = false,
    /** Волны NFC вокруг острова, пока ждём терминал, и вспышка с искрами, когда оплата прошла */
    val fxPay: Boolean = true,
    /** Капсула вздрагивает при смене режима звука, колокольчик звонящего таймера качается */
    val fxShake: Boolean = true,
    /** В режиме энергосбережения Android остров обходится без живых эффектов. По умолчанию выключено */
    val batterySaver: Boolean = false,

    // Жесты
    val tapAction: TapAction = TapAction.EXPAND,
    val doubleTapAction: TapAction = TapAction.NOTHING,
    val longPressAction: TapAction = TapAction.OPEN_APP,
    val swipeTracks: Boolean = true,
    val swipeExpand: Boolean = true,

    // Текст песен
    val lyricsEnabled: Boolean = true,
    val lyricsScroll: Boolean = false,

    // Поведение
    val hideIdle: Boolean = false,
    /** Hide an inactive empty capsule after this many seconds; 0 disables the timer. */
    val idleHideSec: Int = 0,
    val hideInLandscape: Boolean = true,
    val hideWhenPlayerOpen: Boolean = true,
    /** «По расписанию»: остров виден только с [scheduleFrom] до [scheduleTo] часов (можно через полночь) */
    val scheduleOn: Boolean = false,
    val scheduleFrom: Int = 10,
    val scheduleTo: Int = 23,
    val noticeDurationMs: Int = 2500,
    val timerMinutes: Int = 5,
    /** Через сколько секунд без касаний раскрытый остров сворачивается сам; 0 — не сворачивается */
    val autoCollapseSec: Int = 0,
    /** Вторая активность — кружком рядом с капсулой, как на iPhone */
    val bubble: Boolean = true,
    /** Нажатие на пустой остров раскрывает его: часы, заряд и [quickActions] */
    val idleExpand: Boolean = true,
    /** Кнопки раскрытого пустого острова; пусто — только часы и заряд */
    val quickActions: List<QuickAction> = listOf(QuickAction.TIMER, QuickAction.STOPWATCH, QuickAction.FLASHLIGHT),
    /** «Не выгружать остров»: служба с тихим уведомлением, чтобы остров не закрывался вместе с недавними */
    val keepAlive: Boolean = false,
    /** Сколько строк текста видно в карточке уведомления */
    val msgLines: Int = 3,
    /** Уведомления приложения, которое сейчас открыто, тоже приходят в остров */
    val msgInApp: Boolean = false,
    /** Мессенджеры, чьи сообщения уже были в острове, и канал их уведомлений — для «Системных плашек» */
    val msgChannels: Map<String, String> = emptyMap(),
    /** Подсказку «Уведомления приходят дважды?» на главной убрали */
    val bannerHintHidden: Boolean = false,

    // 1.7 — по просьбам из комментариев
    /** Непрозрачность заливки острова, %: 100 — сплошной цвет, меньше — сквозь остров видно, что под ним */
    val islandOpacity: Int = 100,
    /** Ширина раскрытого острова, плашек и уведомлений, % от обычной (почти во всю ширину экрана) */
    val expandedWidthPercent: Int = 100,
    /** Размер текста и значков в раскрытом острове и в уведомлениях, % */
    val contentScale: Int = 100,
    /** С какой стороны от капсулы кружок второй активности */
    val bubbleSide: BubbleSide = BubbleSide.RIGHT,
    /** Вид уведомлений приложений */
    val messageStyle: MessageStyle = MessageStyle.CARD,
    /** Шрифт острова; у [IslandFont.CUSTOM] — файл, выбранный в «Шрифте» */
    val islandFont: IslandFont = IslandFont.INTER,
    /** Название своего шрифта — чтобы показать его в настройках */
    val customFontName: String = "",
    /** Файл своего шрифта в личной папке приложения: у каждого выбора своё имя, чтобы новый шрифт не путался со старым */
    val customFontFile: String = "",
    /** Толщина текста острова: -1 тоньше, 0 как задумано, 1 и 2 — жирнее */
    val fontWeightShift: Int = 0,
    /** Задержка перед появлением события в острове, мс */
    val noticeDelayMs: Int = 0,
    /** Сколько видно уведомление приложения: 0 — как события (с запасом на чтение), -1 — пока не смахнут, иначе секунды */
    val messageSeconds: Int = 0,
    /** Повторы — то же самое сообщение того же приложения ещё раз — не показываются */
    val msgDedupe: Boolean = true,
    /**
     * «История уведомлений»: после плашки уведомление ждёт в острове столько минут — значки приложений в капсуле,
     * список при раскрытии. 0 — выключено, -1 — пока не прочитаете или не очистите
     */
    val historyMinutes: Int = 0,
    /** Показывать и тихие уведомления — те, что система не показывает всплывающими (как у Snapchat и многих приложений) */
    val msgQuiet: Boolean = false,
    /** Свои правила приложений: всегда показывать или никогда */
    val msgAppRules: Map<String, AppRule> = emptyMap(),
    /** Остров на экране блокировки */
    val lockScreen: LockScreenMode = LockScreenMode.SHOW,
    /** Остров в альбомной ориентации; заменяет «Скрывать в альбомной ориентации» */
    val landscape: LandscapeMode = LandscapeMode.HIDE,
    /** Зарядка — короткий индикатор в капсуле при подключении питания */
    val chargingBrief: Boolean = false,

    // Optional presentation controls. Defaults preserve the existing 1.7 layout.
    val idleClockBattery: Boolean = false,
    val preferMusic: Boolean = false,
    val keepExpandedOnOutsideTouch: Boolean = false,
    val adaptiveChargeEta: Boolean = false,
    val showAlarmCreator: Boolean = false,
    val showPlayerBattery: Boolean = false,
    val swipeActivities: Boolean = false,
    val vinylArt: Boolean = false,
    val vinylStyle: VinylStyle = VinylStyle.CLASSIC,
    val playerStyle: PlayerStyle = PlayerStyle.IOS,
    val compactTrackInfo: CompactTrackInfo = CompactTrackInfo.NONE,
    val compactMediaMaxWidth: Int = 0,
    val expandBelowStatusBar: Boolean = false,
    val bubbleGestures: Boolean = false,
    val hideWhenSourceOpen: Boolean = false,
    val collapseOnShade: Boolean = false,
    val hideOnAod: Boolean = false,
    val hideInCaptures: Boolean = true,
    val hideWhileRecording: Boolean = false,
    val evVpn: Boolean = false,
    val evHotspot: Boolean = false,
    val evDebugging: Boolean = false,
    /** -1 preserves the automatic capsule/card radius. */
    val cornerRadius: Int = -1,
    val notchTopRadius: Int = 0,
    val expandedCornerRadius: Int = -1,
    /** Scrollable content limit, in dp; constrained to the screen by the renderer. */
    val expandedMaxHeight: Int = 480,
    val expandedColorEnabled: Boolean = false,
    val expandedColor: Long = 0xFF000000,
    val expandedOutlineColor: Long = 0xFF3A3A40,
    /** -1 inherits the capsule outline. */
    val expandedOutlineWidth: Float = -1f,
    val expandedOutlineOpacity: Int = 100,
    val outlineOpacity: Int = 100,
    /** Per-edge widths; negative values inherit the corresponding uniform outline width. */
    val outlineTopWidth: Float = -1f,
    val outlineRightWidth: Float = -1f,
    val outlineBottomWidth: Float = -1f,
    val outlineLeftWidth: Float = -1f,
    val expandedOutlineTopWidth: Float = -1f,
    val expandedOutlineRightWidth: Float = -1f,
    val expandedOutlineBottomWidth: Float = -1f,
    val expandedOutlineLeftWidth: Float = -1f,

    val bottomGradient: Int = 0,
    val messageIconMode: MessageIconMode = MessageIconMode.DEFAULT,
    /** Kept for settings saved before the three-position choice was added. */
    val messageIconRight: Boolean = false,
    /** Null inherits the saved left/right choice without changing existing notification layouts. */
    val messageIconPosition: MessageIconPosition? = null,
    val batteryPercentOnly: Boolean = false,
    val liveBanner: Boolean = true,
    val actionColorEnabled: Boolean = false,
    val actionColor: Long = 0xFFC6C3F7,

    val mediaOnlySelectedApps: Boolean = false,
    val mediaAllowedApps: Set<String> = emptySet(),
    val idleNetworkRate: Boolean = false,
    val playerGradient: Boolean = true,

    // Tenths of a dp. Null preserves the whole-dp values saved by earlier versions.
    val fineWidth: Int? = null,
    val fineHeight: Int? = null,
    val sizeCenterRemainder: Int = 0,
    val fineOffsetX: Int? = null,
    val fineOffsetY: Int? = null,
    val fineNotchOffsetY: Int? = null,
    val samsungHotspotCount: Boolean = false,
    val mediaExpandedOnly: Boolean = false,
    val galaxyPanel: Boolean = true,
    val galaxyPenEvents: Boolean = true,
    val galaxyMobileUsage: Boolean = false,
    val galaxyThermalEvents: Boolean = false,
    val messagePosition: MessagePosition = MessagePosition.CAPSULE,
    /** 自定义时距屏幕顶部的距离，以 0.1 dp 保存。切换对齐方式时保留。 */
    val messageTopTenths: Int? = null,

) {
    val notificationIconPosition: MessageIconPosition
        get() = messageIconPosition ?: if (messageIconRight) MessageIconPosition.RIGHT else MessageIconPosition.LEFT

    fun withMessageIconPosition(position: MessageIconPosition): IslandSettings = copy(
        messageIconPosition = position,
        messageIconRight = position == MessageIconPosition.RIGHT,
    )

    /** С «Экономией заряда» в энергосбережении Android — как с «Уменьшить эффекты» */
    fun forPowerSave(on: Boolean): IslandSettings = if (on && batterySaver && !reduceEffects) copy(reduceEffects = true) else this

    /** Сейчас часы работы острова: расписание выключено или час [hour] внутри него (22–7 — через полночь) */
    fun inSchedule(hour: Int): Boolean = when {
        !scheduleOn || scheduleFrom == scheduleTo -> true
        scheduleFrom < scheduleTo -> hour in scheduleFrom until scheduleTo
        else -> hour >= scheduleFrom || hour < scheduleTo
    }

    /** Отступ острова сверху: у «Как вырез» остров начинается от самого края экрана */
    val widthDp: Float get() = fineWidth?.coerceIn(500, 4000)?.div(10f) ?: width.toFloat()
    val heightDp: Float get() = fineHeight?.coerceIn(180, 900)?.div(10f) ?: height.toFloat()
    val offsetXDp: Float get() = fineOffsetX?.coerceIn(-2000, 2000)?.div(10f) ?: offsetX.toFloat()
    val topOffsetDp: Float get() = if (notch) {
        fineNotchOffsetY?.coerceIn(-100, 300)?.div(10f) ?: notchOffsetY.coerceIn(-10, 30).toFloat()
    } else {
        fineOffsetY?.let { fine ->
            val top = fine.coerceIn(-100, 1200)
            (2 * top + sizeCenterRemainder.coerceIn(0, 1)).coerceAtMost(2400) / 20f
        } ?: offsetY.toFloat()
    }
    val topOffset: Int get() = kotlin.math.round(topOffsetDp).toInt()

    /** Выбранный материал острова: обычная заливка, матовое стекло или Liquid Glass. */
    val material: IslandMaterial get() = when {
        liquidGlass -> IslandMaterial.GLASS
        frostedGlass -> IslandMaterial.FROSTED
        else -> IslandMaterial.PLAIN
    }

    /** Есть ли у материала живое размытие фона (матовое стекло или Liquid Glass). */
    val usesBackdropBlur: Boolean get() = liquidGlass || frostedGlass

    fun withMaterial(m: IslandMaterial): IslandSettings = copy(
        liquidGlass = m == IslandMaterial.GLASS,
        frostedGlass = m == IslandMaterial.FROSTED,
    )

    /** Пляшет ли эквалайзер */
    val liveEqualizer: Boolean get() = fxEqualizer && !reduceEffects
}

private val legacyEventPairs = mapOf(
    "evCharging" to ("evChargeStart" to "evChargeStop"),
    "evWifi" to ("evWifiOn" to "evWifiOff"),
    "evHeadset" to ("evHeadsetOn" to "evHeadsetOff"),
    "evAirplane" to ("evAirplaneOn" to "evAirplaneOff"),
    "evUsb" to ("evUsbOn" to "evUsbOff"),
)

internal fun Json.decodeIslandSettings(raw: String): IslandSettings {
    val saved = parseToJsonElement(raw).jsonObject
    fun oldToggle(key: String) = (saved[key] as? JsonPrimitive)?.booleanOrNull ?: true
    val settings = buildJsonObject {
        // 旧版语言字段不再使用，迁移时保留其余设置。
        saved.forEach { (key, value) -> if (key != "language") put(key, value) }
        for ((key, pair) in legacyEventPairs) {
            val (on, off) = pair
            if (key !in saved && (on in saved || off in saved)) {
                put(key, JsonPrimitive(oldToggle(on) || oldToggle(off)))
            }
        }
    }
    return decodeFromJsonElement(settings)
}

object SettingsRepo {
    private const val KEY = "settings_v1"
    private const val SETUP_PENDING = "setup_pending"
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        coerceInputValues = true
    }

    private var prefs: SharedPreferences? = null

    /** Настройки уже были сохранены до этого запуска: значит, это обновление, а не первая установка. */
    var hadSavedSettings = false
        private set
    private val _state = MutableStateFlow(IslandSettings())
    val state: StateFlow<IslandSettings> = _state.asStateFlow()
    val current: IslandSettings get() = _state.value
    internal val featureDiscovery = FeatureDiscovery()
    val setupPending: Boolean get() = prefs?.getBoolean(SETUP_PENDING, false) == true

    fun init(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences("island", Context.MODE_PRIVATE)
        prefs = p
        featureDiscovery.load(p)
        hadSavedSettings = p.contains(KEY)
        if (!hadSavedSettings) p.edit().putBoolean(SETUP_PENDING, true).apply()
        p.getString(KEY, null)?.let { raw ->
            runCatching { json.decodeIslandSettings(raw) }.onSuccess { _state.value = it }
        }
        // 1.1 и раньше: размеры по умолчанию были меньше, чем у iPhone — переносим, если их не трогали
        val cur = _state.value
        // 1.4: автоподгонка могла выставить странный вырез камеры — возвращаем по умолчанию
        if (cur.layoutVersion in 2..2) update { copy(cameraGap = IslandSettings().cameraGap, layoutVersion = 3) }
        if (cur.layoutVersion < 2) {
            update {
                copy(
                    width = if (width == 96) 126 else width,
                    height = if (height == 34) 37 else height,
                    offsetY = if (offsetY == 8) 11 else offsetY,
                    layoutVersion = 3,
                )
            }
        }
        // 1.6.2: прежний размер iPhone 126×37 на Android велик — если его не меняли, ставим новый, поменьше
        if (current.layoutVersion < 4) {
            val d = IslandSettings()
            update {
                val old = width == 126 && height == 37
                copy(
                    width = if (old) d.width else width,
                    height = if (old) d.height else height,
                    activeWidth = if (old && activeWidth == 48) d.activeWidth else activeWidth,
                    // Сильная упругость была по умолчанию — переходим на новую, мягче
                    elasticity = if (elasticity == Elasticity.HIGH) d.elasticity else elasticity,
                    layoutVersion = 4,
                )
            }
        }
        migrateTo5()
        if (!hadSavedSettings && GalaxyUltra.current) update { GalaxyUltra.align(this) }
    }

    fun finishSetup(version: String) {
        val completed = current.copy(lastSeenVersion = version)
        prefs?.edit()?.putString(KEY, json.encodeToString(completed))?.remove(SETUP_PENDING)?.apply()
        _state.value = completed
    }

    /**
     * 1.7: вместо «Скрывать в альбомной ориентации» — выбор из трёх. Выключенное скрытие было островом
     * сверху по центру — так и остаётся.
     */
    private fun migrateTo5() {
        if (current.layoutVersion >= 5) return
        update { copy(landscape = if (hideInLandscape) LandscapeMode.HIDE else LandscapeMode.TOP, layoutVersion = 5) }
    }

    fun update(block: IslandSettings.() -> IslandSettings) {
        val next = _state.value.block()
        if (next == _state.value) return
        _state.value = next
        prefs?.edit()?.putString(KEY, json.encodeToString(next))?.apply()
    }

    fun reset() = update { IslandSettings() }

    fun resetAnimations() = update {
        val d = IslandSettings()
        copy(
            expandStyle = d.expandStyle,
            durationPercent = d.durationPercent,
            liquidExpand = d.liquidExpand,
            elasticity = d.elasticity,
            reduceEffects = d.reduceEffects,
        )
    }

    fun resetEffects() = update {
        val d = IslandSettings()
        copy(
            fxBlur = d.fxBlur, fxEqualizer = d.fxEqualizer, trackRhythmEqualizer = d.trackRhythmEqualizer, fxRate = d.fxRate, fxGlow = d.fxGlow, fxPay = d.fxPay,
            fxShake = d.fxShake, batterySaver = d.batterySaver, backdropBlur = d.backdropBlur,
            glowStrength = d.glowStrength, glowSpread = d.glowSpread, glowSoftness = d.glowSoftness,
            glowPulse = d.glowPulse, glowCustomColor = d.glowCustomColor, glowAmbient = d.glowAmbient,
            glowBalance = d.glowBalance, glowColor = d.glowColor,
        )
    }
}

/** Preserve the capsule center in half-tenths, including when height changes by an odd number of steps. */
internal fun IslandSettings.withCalibrationHeight(value: Int): IslandSettings {
    val next = value.coerceIn(180, 900)
    val resized = copy(height = next / 10, fineHeight = next)
    val currentHeight = (heightDp * 10).roundToInt()
    if (notch || next == currentHeight) return resized
    val currentTop = (topOffsetDp * 20).roundToInt()
    val nextTop = (currentTop + currentHeight - next).coerceIn(-200, 2400)
    val top = Math.floorDiv(nextTop, 2)
    return resized.copy(offsetY = top / 10, fineOffsetY = top, sizeCenterRemainder = nextTop - 2 * top)
}
