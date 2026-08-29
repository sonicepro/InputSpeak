package com.pine.inputspeak

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 方案2（字母直接输入）引擎测试。
 *
 * 覆盖：26 字母映射完整性/唯一性、zhong1 全流程、空缓冲声调忽略、
 * 单键 E 清空、逐字母退格、和弦键序无关、五键全按 = z 而非清空。
 */
class ChordEngineV2Test {

    private val engine = ChordEngineV2()

    private fun combinations(items: List<String>, k: Int): List<List<String>> {
        if (k == 0) return listOf(emptyList())
        if (items.isEmpty()) return emptyList()
        val first = items.first()
        val rest = items.drop(1)
        return combinations(rest, k - 1).map { listOf(first) + it } + combinations(rest, k)
    }

    // ── 字母映射：2~5 键共 26 种组合，恰好覆盖 a–z 且无重复 ──

    @Test
    fun letterMap_coversAll26Letters_uniquely() {
        engine.reset()
        val keys = listOf("A", "B", "C", "D", "E")
        val combos = (2..5).flatMap { k -> combinations(keys, k) }
        assertEquals(26, combos.size)

        val letters = combos.map { combo ->
            val r = engine.processChord(combo.toSet())
            assertFalse("组合 $combo 不应结束音节", r.complete)
            assertFalse("组合 $combo 不应请求清空", r.clearRequested)
            r.decoded
        }.toSet()

        assertEquals(26, letters.size)
        assertEquals(('a'..'z').map { it.toString() }.toSet(), letters)
    }

    @Test
    fun fiveKeyChord_isZ_notClear() {
        engine.reset()
        val r = engine.processChord(setOf("A", "B", "C", "D", "E"))
        assertEquals("z", r.decoded)
        assertFalse(r.clearRequested)
    }

    // ── 完整输入流：zhong1 ──

    @Test
    fun type_zhong_thenTone1_completes() {
        engine.reset()
        assertEquals("z", engine.processChord(setOf("A", "B", "C", "D", "E")).decoded)
        assertEquals("h", engine.processChord(setOf("C", "D")).decoded)
        assertEquals("o", engine.processChord(setOf("A", "C", "E")).decoded)
        assertEquals("n", engine.processChord(setOf("A", "C", "D")).decoded)
        assertEquals("g", engine.processChord(setOf("B", "E")).decoded)
        assertEquals("zhong", engine.currentSyllable())
        assertEquals("选声调", engine.stageLabel)

        val r = engine.processChord(setOf("A"))
        assertTrue(r.complete)
        assertEquals("zhong1", r.syllable)
        assertEquals("", engine.currentSyllable())
        assertEquals("拼字母", engine.stageLabel)
    }

    @Test
    fun toneKeys_coverTone1to4() {
        engine.reset()
        engine.processChord(setOf("A", "B")) // a
        assertEquals("a1", engine.processChord(setOf("A")).syllable)
        engine.processChord(setOf("A", "B"))
        assertEquals("a2", engine.processChord(setOf("B")).syllable)
        engine.processChord(setOf("A", "B"))
        assertEquals("a3", engine.processChord(setOf("C")).syllable)
        engine.processChord(setOf("A", "B"))
        assertEquals("a4", engine.processChord(setOf("D")).syllable)
    }

    // ── 声调在空缓冲时忽略 ──

    @Test
    fun tone_withEmptyBuffer_ignored() {
        engine.reset()
        val r = engine.processChord(setOf("A"))
        assertFalse(r.complete)
        assertEquals("", r.syllable)
    }

    // ── 单键 E = 清空 ──

    @Test
    fun singleE_requestsClear() {
        engine.reset()
        engine.processChord(setOf("A", "B")) // a
        assertEquals("a", engine.currentSyllable())
        val r = engine.processChord(setOf("E"))
        assertTrue(r.clearRequested)
        assertFalse(r.complete)
    }

    // ── 退格逐字母删除 ──

    @Test
    fun deleteLast_removesOneLetterAtATime() {
        engine.reset()
        engine.processChord(setOf("A", "B")) // a
        engine.processChord(setOf("B", "D")) // f → "af"
        assertEquals("af", engine.currentSyllable())
        assertTrue(engine.deleteLast())
        assertEquals("a", engine.currentSyllable())
        assertTrue(engine.deleteLast())
        assertEquals("", engine.currentSyllable())
        assertFalse(engine.deleteLast())
    }

    // ── 和弦键序无关：CD 与 DC 等价 ──

    @Test
    fun chordOrder_insensitive() {
        engine.reset()
        assertEquals("h", engine.processChord(setOf("D", "C")).decoded)
        assertEquals("h", engine.processChord(setOf("C", "D")).decoded)
    }

    // ── reset ──

    @Test
    fun reset_clearsBuffer() {
        engine.reset()
        engine.processChord(setOf("A", "B"))
        assertEquals("a", engine.currentSyllable())
        engine.reset()
        assertEquals("", engine.currentSyllable())
        assertEquals("拼字母", engine.stageLabel)
    }

    // ── 只读预览：按压时即显示解码结果，且不改状态 ──

    @Test
    fun preview_letterChords_matchesDecode_withoutStateChange() {
        engine.reset()
        assertEquals("z", engine.previewChord(setOf("A", "B", "C", "D", "E")))
        assertEquals("b", engine.previewChord(setOf("A", "C")))
        assertEquals("清空", engine.previewChord(setOf("E")))
        // 预览不改状态：缓冲仍为空、阶段不变
        assertEquals("", engine.currentSyllable())
        assertEquals("拼字母", engine.stageLabel)
    }

    @Test
    fun preview_toneKey_withEmptyBuffer_isInvalid() {
        engine.reset()
        assertEquals("?", engine.previewChord(setOf("A")))
    }

    @Test
    fun preview_toneKey_afterLetters_matchesDecode() {
        engine.reset()
        engine.processChord(setOf("A", "B")) // a
        assertEquals("1", engine.previewChord(setOf("A")))
        assertEquals("a", engine.currentSyllable()) // 未提交声调
        assertEquals("选声调", engine.stageLabel)
    }
}
