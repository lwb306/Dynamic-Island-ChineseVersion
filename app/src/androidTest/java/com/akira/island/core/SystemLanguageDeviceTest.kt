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
            assertEquals("搜索设置", tr("Поиск по настройкам", "Search settings"))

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
