package com.akira.island.service

import com.akira.island.core.RecordingKind
import java.util.Locale

internal data class RecordingMatch(
    val kind: RecordingKind? = null,
    val stopOnTap: Boolean = false,
    val paused: Boolean = false,
    val playback: Boolean = false,
    val finished: Boolean = false,
    val ignoreNotification: Boolean = false,
) {
    val recording get() = kind != null
    val screen get() = kind == RecordingKind.SCREEN
}

private val samsungRecorders = setOf("com.samsung.android.app.screenrecorder", "com.samsung.android.app.smartcapture")
internal fun isSamsungRecorder(pkg: String) = pkg in samsungRecorders
private val samsungScreenLabels = setOf("录屏", "录屏中", "屏幕录制", "屏幕录像机", "正在录制屏幕", "录制屏幕",
    "屏幕录制中", "屏幕录制已暂停", "录屏已暂停", "螢幕錄影", "螢幕錄影已暫停")
private val screenRecorders = samsungRecorders + setOf("com.miui.screenrecorder", "com.coloros.screenrecorder", "com.oplus.screenrecorder",
    "com.huawei.screenrecorder",
    "com.hihonor.screenrecorder", "com.android.systemui")
private val voiceRecorders = setOf("com.android.soundrecorder", "com.miui.soundrecorder", "com.coloros.soundrecorder",
    "com.oplus.soundrecorder", "com.sec.android.app.voicenote", "com.google.android.apps.recorder", "com.huawei.soundrecorder",
    "com.hihonor.soundrecorder", "com.android.bbksoundrecorder", "com.asus.soundrecorder", "com.transsion.soundrecorder",
    "com.samsung.android.app.voicenote", "com.vivo.soundrecorder", "com.realme.soundrecorder", "com.nothing.soundrecorder")
private val voiceRecorderComponents = setOf("soundrecorder", "voicerecorder", "voicenote", "audiorecorder")
private val cameraPackageParts = setOf("camera", "camera2", "camera3", "googlecamera", "snapcam", "opencamera")
private val recordingWords = listOf("record", "запис", "grava", "grab", "rekam", "aufnahme", "enregistr", "registraz",
    "nagryw", "kayıt", "đang ghi", "录", "錄", "録", "녹음", "녹화", "жазба", "жазып")
private val activeWords = listOf("recording", "идет запись", "запись экрана", "запись звука", "аудиозапись",
    "perekaman", "sedang merekam", "enregistrement en cours", "grabando", "gravando", "正在录", "正在錄", "录音中", "錄音中", "录屏中", "錄屏中", "녹음 중", "녹화 중")
private val pausedRecordingStatuses = setOf("recording paused", "audio recording paused", "запись приостановлена",
    "запис призупинено", "aufnahme pausiert", "enregistrement en pause", "grabación en pausa", "gravação pausada",
    "录音已暂停", "錄音已暫停", "录屏已暂停", "屏幕录制已暂停", "螢幕錄影已暫停")
private val activeRecordingStatuses = pausedRecordingStatuses + setOf("currently recording", "recording in progress",
    "идет запись", "идет запись звука", "триває запис", "йде запис",
    "aufnahme läuft", "enregistrement en cours", "grabación en curso", "gravação em andamento", "registrazione in corso",
    "sedang merekam", "kayıt yapılıyor", "đang ghi âm", "正在录音", "正在錄音", "录音中", "錄音中", "녹음 중", "録音中")
private val audioRecordingLabels = setOf("audio recording", "recording audio", "voice recording", "запись звука", "аудиозапись", "录音", "錄音")
private val liveTitles = audioRecordingLabels + setOf("recording", "recording paused", "запись", "запись приостановлена",
    "screen recording", "запись экрана", "enregistrement", "rekaman", "录屏", "錄屏", "屏幕录制", "螢幕錄影")
private val elapsedSuffix = Regex("""[\s·•:–-]+\d{1,2}:\d{2}(?::\d{2})?(?:[.,]\d{1,3})?$""")
private val screenWords = listOf("screen", "экран", "layar", "tela", "pantalla", "écran", "bildschirm", "屏幕", "螢幕", "录屏", "錄屏", "画面", "畫面", "화면")
private val videoWords = listOf("video", "видео", "відео", "vídeo", "видеозапись", "動画", "视频", "影片", "동영상")
private val voiceWords = listOf("voice", "audio", "sound", "диктофон", "звука", "голоса", "аудио", "suara", "voix", "vocal", "เสียง", "녹음", "录音", "錄音")
private val stopWords = listOf("стоп", "останов", "заверш", "stop", "finish", "berhenti", "hentikan", "parar", "detener",
    "тоқтату", "аяқтау", "beenden", "arrêter", "停止", "结束", "結束", "終了", "중지")
private val pauseWords = listOf("pause", "пауза", "приостанов", "призупин", "pausa", "pausier", "jeda", "暂停", "暫停", "一時停止", "일시")
private val resumeWords = listOf("resume", "продолж", "возобнов", "продовж", "fortsetz", "riprend", "retomar", "continuar", "lanjut",
    "reprendre", "继续", "繼續", "再開")
private val saveWords = listOf("save", "сохран", "готово", "done", "salvar", "simpan", "guardar", "enregistrer", "保存", "저장")
private val playbackWords = listOf("playing", "playback", "listening", "воспроизв", "прослуш", "reproduciendo", "reproduzindo", "pemutaran", "正在播放", "播放中", "回放", "回聽", "回听")
private val finishedWords = listOf("recording saved", "saved recording", "recording complete", "recording finished", "recording stopped",
    "saving recording", "processing recording", "запись сохраняется", "сохранение записи", "запись сохран", "запись заверш", "запись останов", "записано", "rekaman disimpan", "enregistrement terminé",
    "录屏已保存", "屏幕录制文件已保存", "屏幕录制已保存", "已保存录屏", "已保存屏幕录制", "录屏已结束", "屏幕录制已结束",
    "正在保存录屏", "正在保存屏幕录制", "屏幕录制已停止", "录音已保存", "錄音已儲存", "录制完成", "錄製完成",
    "录屏已停止", "錄屏已停止", "正在保存录音", "正在儲存錄音")
private val transferWords = listOf("download", "upload", "загруз", "скачив", "unduh", "mengunggah", "télécharg", "下载", "下載", "上传", "上傳")

private fun String.normalized() = normalizeRecognitionText(this).lowercase(Locale.ROOT).replace('ё', 'е')
private fun String.statusLabel(): String {
    val label = normalized().trim().trimEnd('.', '…').trimEnd()
    return if (':' in label) label.replace(elapsedSuffix, "").trimEnd() else label
}

internal fun isExplicitRecordingStatus(text: String) = text.statusLabel().let { it in activeRecordingStatuses || it in audioRecordingLabels }
internal fun isRecordingLayoutStatus(text: String) = text.statusLabel().let { label ->
    label in liveTitles || label in activeRecordingStatuses || finishedWords.any { label.startsWith(it) } ||
        recordingWords.any { it in label } && (screenWords.any { it in label } || videoWords.any { it in label })
}
private fun isCameraPackage(pkg: String) = pkg.normalized().split('.').any { it in cameraPackageParts }
internal fun isVoiceRecorderPackage(pkg: String) = pkg in voiceRecorders ||
    pkg.substringAfterLast('.') in voiceRecorderComponents && !isCameraPackage(pkg)

internal fun isStopRecordingAction(title: String) = title.normalized().let { t ->
    // «Приостановить запись» contains «останов», but its action is Pause, never Stop.
    !pauseWords.any { it in t } && !resumeWords.any { it in t } && stopWords.any { it in t }
}
internal fun isPauseRecordingAction(title: String) = title.normalized().let { t -> pauseWords.any { it in t } }
internal fun isResumeRecordingAction(title: String) = title.normalized().let { t -> resumeWords.any { it in t } }
/** Save/Done ends a recording in Recorder, but must not become a destructive Stop action in arbitrary apps. */
internal fun isSaveRecordingAction(pkg: String, title: String) =
    pkg in voiceRecorders && title.normalized().let { t -> saveWords.any { it in t } }

internal fun isFinishRecordingAction(pkg: String, title: String) =
    isStopRecordingAction(title) || isSaveRecordingAction(pkg, title)

internal fun isSpecificRecordingAction(title: String): Boolean = title.normalized().let { t ->
    recordingWords.any { it in t } && (isStopRecordingAction(t) || isPauseRecordingAction(t) || isResumeRecordingAction(t))
}

/** Use the recorder's notification to distinguish capture from playback of a saved file. */
internal fun classifyRecording(
    pkg: String, title: String, text: String, ongoing: Boolean, hasStopAction: Boolean,
    hasChronometer: Boolean = false, hasElapsedTime: Boolean = false, hasPauseAction: Boolean = false,
    hasResumeAction: Boolean = false, foregroundService: Boolean = false, hasProgress: Boolean = false,
    mediaNotification: Boolean = false, hasRecordingAction: Boolean = false, hasSaveAction: Boolean = false,
): RecordingMatch {
    val heading = title.statusLabel()
    val status = text.normalized()
    val combined = "$heading $status"
    val recordWords = recordingWords.any { it in combined }
    val knownScreen = pkg in screenRecorders && (pkg != "com.android.systemui" || recordWords)
    val screen = knownScreen || screenWords.any { it in combined }
    val video = recordWords && videoWords.any { it in combined }
    val trustedVoice = pkg in voiceRecorders
    val knownVoice = trustedVoice || !screen && !video && isVoiceRecorderPackage(pkg)
    val known = knownScreen || knownVoice
    val pauseOrResume = hasPauseAction || hasResumeAction
    val voiceControls = knownVoice && (hasRecordingAction || hasSaveAction && pauseOrResume)
    val reportedSession = status.lineSequence().any { it.statusLabel() in activeRecordingStatuses }
    val currentStatus = reportedSession || !mediaNotification && status.lineSequence().any { it.statusLabel() in audioRecordingLabels }
    val currentTitle = heading in activeRecordingStatuses || !mediaNotification && heading in audioRecordingLabels
    // When recording controls or a live status identify an active recording, the title can be any file name.
    val description = if (voiceControls || knownVoice && reportedSession) status else combined
    if (finishedWords.any { it in description }) return RecordingMatch(finished = true)
    // SmartCapture also posts screenshot notifications. Only trust a live recorder label.
    val samsungSession = pkg in samsungRecorders && (ongoing || foregroundService) && !mediaNotification &&
        (heading in samsungScreenLabels || status.lineSequence().any { it.statusLabel() in samsungScreenLabels })
    val explicitActive = samsungSession || activeWords.any { it in combined } || heading in
        setOf("запись", "аудиозапись", "enregistrement", "rekaman", "録音", "녹음")
    val tapStop = recordWords && isStopRecordingAction(combined) &&
        listOf("tap", "touch", "нажм", "коснит", "tocar", "ketuk", "appuyez", "点击", "點擊", "轻触", "輕觸").any { it in combined }
    // Recorder can use MediaStyle for its recording service as well as for playing saved files.
    // A media token is not a recording veto, and generic playback Pause/Stop is not recording evidence.
    val playback = (knownVoice || mediaNotification) && !voiceControls &&
        playbackWords.any { it in description } && !hasRecordingAction
    if (playback) return RecordingMatch(playback = true)
    val liveTitle = heading in liveTitles
    val liveStatus = if (mediaNotification) reportedSession || status.lineSequence().any { it.statusLabel() in liveTitles }
        else activeWords.any { it in status }
    val controls = hasStopAction || hasPauseAction || hasResumeAction
    val timing = hasChronometer || hasElapsedTime
    val ongoingEvidence = ongoing || foregroundService || controls || timing
    val audio = voiceWords.any { it in combined }
    val transfer = transferWords.any { it in description }
    if (!known && !transfer && (ongoing || foregroundService || controls || hasChronometer)) {
        val camera = !screen && (recordWords || timing) && (!hasProgress || hasChronometer || hasRecordingAction) &&
            isCameraPackage(pkg)
        if (camera || !screen && (!hasProgress || hasRecordingAction) && video && (!mediaNotification || hasRecordingAction)) {
            return RecordingMatch(ignoreNotification = true)
        }
    }

    // Recorder may expose only its current status and one action. A media title needs another live
    // signal because it can also be the name of a saved recording.
    val captureStatus = (currentStatus || currentTitle) && when {
        knownVoice -> !mediaNotification || !hasStopAction && ongoingEvidence
        knownScreen -> false
        audio -> ongoingEvidence && (!mediaNotification || hasRecordingAction || reportedSession && !hasStopAction)
        else -> !mediaNotification && timing && pauseOrResume
    }
    val voiceStatus = (liveTitle || liveStatus) && (!mediaNotification || trustedVoice && !hasStopAction)
    val confirmedCapture = voiceControls || captureStatus || !known && hasRecordingAction && timing || knownVoice &&
        (voiceStatus && (controls || timing) || !mediaNotification && timing && pauseOrResume)
    if (mediaNotification && !tapStop && !hasRecordingAction && !confirmedCapture && !(knownScreen && (liveTitle || liveStatus))) {
        return RecordingMatch(playback = true)
    }
    if (!ongoing && !foregroundService && !confirmedCapture && !(known && controls && (explicitActive || hasRecordingAction))) return RecordingMatch()
    if (!tapStop && (transfer ||
            hasProgress && (!known || !explicitActive && !hasChronometer && !hasPauseAction && !hasResumeAction))) return RecordingMatch()
    val recording = tapStop || confirmedCapture || known && (explicitActive || timing || controls) ||
        recordWords && controls || explicitActive && timing
    if (!recording) return RecordingMatch()
    val kind = when {
        knownScreen -> RecordingKind.SCREEN
        knownVoice -> RecordingKind.VOICE
        screen -> RecordingKind.SCREEN
        audio -> RecordingKind.VOICE
        else -> RecordingKind.GENERIC
    }
    return RecordingMatch(kind, tapStop, paused = hasResumeAction && !hasPauseAction ||
        listOf("paused", "пауза", "приостановлена", "приостановлено", "en pause").any { it in description } ||
        status.lineSequence().any { it.statusLabel() in pausedRecordingStatuses } ||
        !voiceControls && !currentStatus && heading.statusLabel() in pausedRecordingStatuses)
}
