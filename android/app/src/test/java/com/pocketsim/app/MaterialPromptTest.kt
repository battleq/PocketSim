package com.pocketsim.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 材料库提示词回归（v1.2.48）：
 * 用户明确说出的材料名（含用户自定义材料，如"榆木"）必须原样使用，
 * 禁止被 AI 替换成"更常见"的材料（如"松木"）并在标题里写"暂按XX替代"。
 */
class MaterialPromptTest {

    private fun session(names: List<String>, language: String = LocaleStore.LANG_ZH) = ChatSession(
        aiClientProvider = { FakeAiClient(emptyList()) },
        greeting = "你好",
        language = language,
        materialNamesProvider = { names }
    )

    @Test
    fun customMaterialIsInjectedAndMustNotBeSubstituted() {
        val p = session(listOf("榆木", "松木", "Q235钢")).buildSystemPrompt()
        assertTrue("自定义材料名应注入提示词", p.contains("榆木"))
        assertTrue("必须禁止替换用户指定材料", p.contains("严禁把用户指定的材料替换"))
        assertTrue("必须禁止写\"暂按XX替代\"备注", p.contains("保守替代"))
        // 旧的"库外就找替代"分支必须消失
        assertFalse(p.contains("用最接近的内置材料代替"))
    }

    @Test
    fun englishPromptForbidsSubstitution() {
        val p = session(listOf("Elm"), LocaleStore.LANG_EN).buildSystemPrompt()
        assertTrue(p.contains("copy that name VERBATIM"))
        assertFalse(p.contains("substitute the closest built-in material"))
    }

    @Test
    fun emptyLibraryStillForbidsSubstitution() {
        // 引擎冷启动未就绪时清单为空，也必须照抄用户材料名
        val p = session(emptyList()).buildSystemPrompt()
        assertTrue(p.contains("清单暂未加载"))
        assertTrue(p.contains("严禁把用户指定的材料替换"))
    }
}
