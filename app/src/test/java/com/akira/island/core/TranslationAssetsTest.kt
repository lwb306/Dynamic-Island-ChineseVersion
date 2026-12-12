package com.akira.island.core

import java.io.File
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.*
import org.junit.Test

class TranslationAssetsTest {
    private val main = File("src/main")

    @Test fun interfaceHasOneLocale() {
        assertEquals("zh", Lang.code)
        assertEquals(Locale.SIMPLIFIED_CHINESE, Lang.locale)
    }

    @Test fun androidDefaultsDoNotDependOnTheSystemLanguage() {
        val res = main.resolve("res")
        val parser = DocumentBuilderFactory.newInstance().newDocumentBuilder()
        for (file in listOf("strings.xml", "settings_screens.xml")) {
            val nodes = parser.parse(res.resolve("values/$file")).getElementsByTagName("string")
            assertTrue(nodes.length > 0)
            for (i in 0 until nodes.length) {
                val value = nodes.item(i).textContent
                assertTrue(value.isNotBlank())
                assertFalse(value.any { it in '\u0400'..'\u04ff' })
            }
            assertTrue(res.listFiles().orEmpty().none { it.name != "values" && it.resolve(file).exists() })
        }
    }

    @Test fun onlyChineseReleaseNotesArePackaged() {
        val assets = main.resolve("assets")
        assertEquals(listOf("whatsnew.zh.md"), assets.list().orEmpty().filter { it.startsWith("whatsnew") })
        assertTrue(assets.resolve("whatsnew.zh.md").readText().any { it in '\u3400'..'\u9fff' })
        assertTrue(assets.resolve("i18n").listFiles().isNullOrEmpty())
    }

    @Test fun parametersAreSubstitutedOnce() {
        assertEquals("来自应用{1}的 3 条消息", formatText("来自{0}的 {1} 条消息", "应用{1}", 3))
        assertEquals("2 台设备，2 条记录", formatText("{0} 台设备，{0} 条记录", 2))
    }

    @Test fun noLanguagePickerIsExposed() {
        val features = main.resolve("java/com/akira/island/ui/screens/FeaturesScreen.kt").readText()
        assertFalse("languageDialog" in features)
        assertTrue("重置所有设置" in features)
    }
}
