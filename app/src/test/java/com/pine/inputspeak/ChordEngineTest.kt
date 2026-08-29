package com.pine.inputspeak

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 方案1（拼音编码）引擎回归测试。
 *
 * 覆盖从会话层下沉到引擎的「五键全按清空」规则，
 * 以及清空标志不应污染状态机、常规四段式流程仍可用。
 */
class ChordEngineTest {

    @Test
    fun fullFiveKeyChord_requestsClear() {
        val engine = ChordEngine()
        val r = engine.processChord(setOf("A", "B", "C", "D", "E"))
        assertTrue(r.clearRequested)
        assertFalse(r.complete)
    }

    @Test
    fun fiveKeyChord_onlyRequestsClear_doesNotFeedStateMachine() {
        val engine = ChordEngine()
        engine.processChord(setOf("A", "B", "C", "D", "E"))
        // 清空后引擎应仍在声母阶段，可正常继续输入
        assertEquals("m", engine.processChord(setOf("A", "B")).decoded)
    }

    @Test
    fun ma_lightTone_flow_stillWorks() {
        val engine = ChordEngine()
        assertEquals("m", engine.processChord(setOf("A", "B")).decoded)   // 声母 m
        assertEquals("无介音", engine.processChord(setOf("A")).decoded)   // 开口呼
        assertEquals("a", engine.processChord(setOf("A")).decoded)        // 韵基 a
        val r = engine.processChord(setOf("E"))                            // 轻声 5
        assertTrue(r.complete)
        assertEquals("ma5", r.syllable)
    }

    @Test
    fun zhang_flow_stillWorks() {
        val engine = ChordEngine()
        assertEquals("zh", engine.processChord(setOf("C", "D")).decoded)  // 声母 zh
        assertEquals("无介音", engine.processChord(setOf("A")).decoded)   // 开口呼
        assertEquals("ang", engine.processChord(setOf("C", "D")).decoded) // 韵基 ang
        val r = engine.processChord(setOf("A"))                            // 阴平
        assertTrue(r.complete)
        assertEquals("zhang1", r.syllable)
    }

    @Test
    fun zhong_flow_usesBCD_forOng() {
        val engine = ChordEngine()
        assertEquals("zh", engine.processChord(setOf("C", "D")).decoded)  // 声母 zh
        assertEquals("无介音", engine.processChord(setOf("A")).decoded)   // 开口呼
        assertEquals("ong", engine.processChord(setOf("B", "C", "D")).decoded) // 韵基 ong
        val r = engine.processChord(setOf("A"))                            // 阴平
        assertTrue(r.complete)
        assertEquals("zhong1", r.syllable)
    }

    // ── 只读预览：按压时即显示解码结果，且不推进状态机 ──

    @Test
    fun preview_zhongFlow_matchesDecode_withoutCommitting() {
        val engine = ChordEngine()
        // 声母阶段
        assertEquals("zh", engine.previewChord(setOf("C", "D")))
        assertEquals("∅(零)", engine.previewChord(setOf("A", "D", "E")))
        assertEquals("声母", engine.stageLabel) // 预览未推进状态机
        engine.processChord(setOf("C", "D"))    // zh
        // 介音阶段
        assertEquals("u", engine.previewChord(setOf("C")))
        assertEquals("无介音", engine.previewChord(setOf("A")))
        engine.processChord(setOf("C"))         // u 介音
        // 韵基阶段
        assertEquals("ong", engine.previewChord(setOf("B", "C", "D")))
        assertEquals("uang", engine.previewChord(setOf("C", "D")))   // u + ang
        assertEquals("?", engine.previewChord(setOf("A", "B", "E"))) // 非法韵基
        engine.processChord(setOf("B", "C", "D")) // ong
        // 声调阶段
        assertEquals("1", engine.previewChord(setOf("A")))
        assertEquals("?", engine.previewChord(setOf("A", "B")))      // 双键非声调
        assertEquals("清空", engine.previewChord(setOf("A", "B", "C", "D", "E")))
        assertEquals("zhong", engine.currentSyllable()) // 全程未提交
    }
}
