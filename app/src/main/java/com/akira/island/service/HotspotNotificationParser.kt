package com.akira.island.service

import java.util.Locale

/** Original parser of public notification text. Callers must verify the system source first. */
internal object HotspotNotificationParser {
    private val topic = Regex("\\bhotspot\\b|точк[а-я]* доступ[а-я]*|titik akses|ponto de acesso|punto de acceso|point d.accès|кіру нүктесі|қатынау нүктесі|热点|熱點|无线网络共享|無線網路共享|(?:wi-fi|wlan)\\s*(?:网络共享|網路共享|网络分享|網路分享|网络共用|網路共用)")
    private val onState = "enabled|turned on|on\\b|active\\b|включен|активн|diaktifkan|aktif|ativado|activado|activé|қосулы|已开启|已開啟|已打开|已打開|已启用|已啟用|已開放|开启中|開啟中|正在运行|正在運行|使用中"
    private val on = Regex("(?:${topic.pattern})\\s*(?:is\\s*)?[:：·-]?\\s*(?:$onState)")
    private val standaloneOn = Regex("^(?:$onState)[.!。！]?$", RegexOption.IGNORE_CASE)
    private val offState = "disabled|turned off|(?:is )?off|inactive|not active|выключен[а-я]*|отключен[а-я]*|не включен[а-я]*|dinonaktifkan|desativado|desactivado|désactivé|өшірулі|已关闭|已關閉|已自动关闭|已自動關閉|已停用|未开启|未開啟"
    private val off = Regex("(?:${topic.pattern})\\s*(?:(?:wi-fi|is|was|была?)\\s*)?[:：·-]?\\s*(?:$offState)")
    private val standaloneOff = Regex("^(?:$offState)[.!。！]?$")
    private val counts = listOf(
        Regex("(?<![\\d.,])([0-9]{1,3})\\s+(?:devices?|clients?)\\s+(?:are\\s+)?connected\\b"),
        Regex("\\b([0-9]{1,3})\\s+connected\\s+(?:devices?|clients?)\\b"),
        Regex("\\bconnected\\s+(?:devices?|clients?)\\s*[:：]\\s*([0-9]{1,3})(?![\\d.,])"),
        Regex("подключено\\s+(?:устройств[а-я]*\\s*[:：]?\\s*)?([0-9]{1,3})(?![\\d.,])"),
        Regex("(?<![\\d.,])([0-9]{1,3})\\s+(?:подключ[её]нн[а-я]*\\s+устройств[а-я]*|устройств[а-я]*\\s+подключ[её]н[а-я]*)"),
        Regex("(?<![\\d.,])([0-9]{1,3})\\s+(?:perangkat\\s+terhubung|dispositivos?\\s+(?:conectados?|ligados?)|appareils?\\s+connectés?|құрылғы\\s+қосылған)"),
        Regex("(?:terhubung|қосылған құрылғылар)\\s*[:：]\\s*([0-9]{1,3})(?![\\d.,])"),
        Regex("(?:已连接|已連線|已連接|连接了|連線了|連接了)\\s*[:：]?\\s*([0-9]{1,3})\\s*(?:个|個|台|部)?\\s*(?:设备|裝置|設備)"),
        Regex("(?<![\\d.,])([0-9]{1,3})\\s*(?:个|個|台|部)?\\s*(?:设备|裝置|設備)\\s*(?:已连接|已連線|已連接)"),
        Regex("(?:已连接设备|已連接設備|已連線裝置|连接设备数|連線裝置數)\\s*[:：]\\s*([0-9]{1,3})(?![\\d.,])"),
    )
    private val noClients = Regex("no (?:devices?|clients?) connected|нет подключ[её]нных устройств|устройства не подключены|tidak ada perangkat terhubung|nenhum dispositivo conectado|ningún dispositivo conectado|aucun appareil connecté|没有设备连接|沒有裝置連線|无设备连接|無裝置連線|未连接设备|未連線裝置")

    fun parse(trustedSource: Boolean, ongoing: Boolean, texts: List<String>): HotspotEvidence? {
        if (!trustedSource) return null
        val text = normalizeRecognitionText(texts.take(12).joinToString("\n") { it.take(1_000) })
            .lowercase(Locale.ROOT).replace('ё', 'е')
        // Android's VPN notification may contain the name of the unrelated Hotspot Shield app.
        if ("hotspot shield" in text) return null
        if (!topic.containsMatchIn(text)) return null
        if (off.containsMatchIn(text) || text.lines().any { standaloneOff.matches(it.trim()) }) return HotspotEvidence(false)
        val found = counts.flatMap { pattern -> pattern.findAll(text).mapNotNull { it.groupValues[1].toIntOrNull() }.toList() }.toMutableSet()
        if (noClients.containsMatchIn(text)) found += 0
        val clients = found.singleOrNull()
        return if (ongoing || clients != null || on.containsMatchIn(text) || text.lines().any { standaloneOn.matches(it.trim()) }) {
            HotspotEvidence(true, clients)
        } else null
    }
}
