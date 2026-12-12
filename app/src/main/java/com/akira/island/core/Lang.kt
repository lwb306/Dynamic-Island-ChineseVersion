package com.akira.island.core

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import java.util.Locale

/** 界面语言固定为简体中文，不影响通知原文、应用名称和媒体元数据。 */
object Lang {
    const val code = "zh"
    val locale: Locale = Locale.SIMPLIFIED_CHINESE
}

private val slot = Regex("""\{(\d+)\}""")

/** 单次替换，避免把应用名或通知中自带的占位符再次展开。 */
internal fun formatText(template: String, vararg args: Any?): String = slot.replace(template) {
    val index = it.groupValues[1].toIntOrNull()
    if (index != null && index in args.indices) args[index].toString() else it.value
}

@Composable
fun LangScope(content: @Composable () -> Unit) {
    val system = LocalConfiguration.current
    val chinese = remember(system) { Configuration(system).apply { setLocale(Lang.locale) } }
    CompositionLocalProvider(LocalConfiguration provides chinese, LocalLayoutDirection provides LayoutDirection.Ltr, content = content)
}
