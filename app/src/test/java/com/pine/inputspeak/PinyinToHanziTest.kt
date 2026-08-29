package com.pine.inputspeak

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * 拼音转汉字测试。
 * 重点覆盖「ü 在 j/q/x 后省点」的拼写归一化 —
 * 和弦引擎撮口呼输出 xüe3，而标准拼音（及映射表）为 xue3。
 */
class PinyinToHanziTest {

    private val converter = PinyinToHanzi()

    // ── j/q/x + ü：带两点的引擎拼写应等价于标准拼写 ──

    @Test
    fun convert_xue_withUmlaut_returnsSnow() {
        assertEquals("雪", converter.convert("xüe3"))
        assertEquals("雪", converter.convert("xue3"))
        assertEquals("血", converter.convert("xüe4"))
    }

    @Test
    fun convert_jue_qun_xun_withUmlaut_normalized() {
        assertEquals("决", converter.convert("jüe2"))
        assertEquals("勋", converter.convert("xün1"))
        assertEquals("宣", converter.convert("xüan1"))
    }

    @Test
    fun convert_pinyinAndTone_overload_alsoNormalizes() {
        assertEquals("雪", converter.convert("xüe", 3))
        assertEquals("雪", converter.convert("xue", 3))
    }

    // ── 回归：n/l 后的 ü 不省点，保持原有行为 ──

    @Test
    fun convert_umlautAfterNL_stillWorks() {
        assertEquals("律", converter.convert("lü4"))
        assertEquals("女", converter.convert("nü3"))
        assertEquals("律", converter.convert("lv4"))
    }

    @Test
    fun convert_unknownSyllable_returnsNull() {
        assertNull(converter.convert("xüe6"))
        assertNull(converter.convert("abc1"))
    }
}
