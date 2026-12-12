package com.akira.island.core

import android.content.res.Configuration
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.akira.island.R
import com.akira.island.data.IslandMaterial
import com.akira.island.data.QuickAction
import java.util.Locale
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SystemLanguageDeviceTest {
    @Test fun labelsRemainChineseRegardlessOfSystemLocale() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        for (tag in listOf("zh-CN", "en-US", "ru-RU", "fr-FR", "id-ID", "ar-EG")) {
            val configuration = Configuration(context.resources.configuration).apply { setLocale(Locale.forLanguageTag(tag)) }
            val local = context.createConfigurationContext(configuration)
            assertEquals("灵动岛中文版", local.getString(R.string.app_name))
            assertEquals("灵动岛中文版", local.getString(R.string.a11y_label))
            assertEquals("灵动岛中文版", local.getString(R.string.tile_label))
            assertEquals("动态卡片", local.getString(R.string.cards_title))
            assertEquals("系统事件", local.getString(R.string.events_title))
        }
    }

    @Test fun menusAndFormatsAreChinese() {
        assertEquals(Locale.SIMPLIFIED_CHINESE, Lang.locale)
        assertEquals("液态玻璃", IslandMaterial.GLASS.title)
        assertEquals("秒表", QuickAction.STOPWATCH.title)
        assertEquals("第 2 步，共 3 步", formatText("第 {0} 步，共 3 步", 2))
    }
}
