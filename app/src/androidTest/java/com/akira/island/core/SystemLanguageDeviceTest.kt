package com.akira.island.core

import android.content.res.Configuration
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.akira.island.R
import com.akira.island.data.AppLanguage
import com.akira.island.data.SettingsRepo
import java.util.Locale
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SystemLanguageDeviceTest {
    @Test fun simplifiedChineseUsesItsCatalogForSystemAndManualSelection() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        SettingsRepo.init(context)
        val saved = SettingsRepo.current.language
        try {
            val chinese = Configuration(context.resources.configuration).apply { setLocale(Locale.SIMPLIFIED_CHINESE) }
            val chineseContext = context.createConfigurationContext(chinese)
            Lang.init(chineseContext)
            SettingsRepo.update { copy(language = AppLanguage.SYSTEM) }
            assertEquals("zh", Lang.code)
            assertEquals("灵动岛中文版", chineseContext.getString(R.string.app_name))
            assertEquals("动态卡片", chineseContext.getString(R.string.cards_title))
            assertEquals("系统事件", chineseContext.getString(R.string.events_title))
            assertEquals("电量降至 5% 时显示", chineseContext.getString(R.string.events_low_battery_hint, 5))
            assertEquals("搜索设置", tr("Поиск по настройкам", "Search settings"))
            assertEquals("液态玻璃", com.akira.island.data.IslandMaterial.GLASS.title)

            val english = Configuration(context.resources.configuration).apply { setLocale(Locale.ENGLISH) }
            Lang.init(context.createConfigurationContext(english))
            SettingsRepo.update { copy(language = AppLanguage.ZH) }
            assertEquals(Locale.SIMPLIFIED_CHINESE, Lang.locale)
            assertEquals("第 2 步，共 3 步", trf("Шаг {0} из 3", "Step {0} of 3", 2))
        } finally {
            Lang.init(context)
            SettingsRepo.update { copy(language = saved) }
        }
    }

    @Test fun systemChoiceHonorsAndroidAppLocaleAndTranslatesNewSettings() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        SettingsRepo.init(context)
        val saved = SettingsRepo.current.language
        try {
            val config = Configuration(context.resources.configuration).apply { setLocale(Locale.forLanguageTag("id-ID")) }
            Lang.init(context.createConfigurationContext(config))
            SettingsRepo.update { copy(language = AppLanguage.SYSTEM) }
            assertEquals("id", Lang.code)
            assertEquals("Warna dan garis tepi", tr("Цвет и рамка", "Color and border"))
            assertEquals("Cari pengaturan", tr("Поиск по настройкам", "Search settings"))
        } finally {
            Lang.init(context)
            SettingsRepo.update { copy(language = saved) }
        }
    }
}
