package com.pine.inputspeak

/**
 * 五键发声 — 方案2（字母直接输入）核心引擎。
 *
 * 规则（见《五键发声2.md》）：
 * - 2~5 键和弦 → 拼音字母，26 个字母恰好用尽 C(5,2)+C(5,3)+C(5,4)+C(5,5)=26 种组合；
 * - 单键 A/B/C/D → 声调 1/2/3/4，并结束当前音节；
 * - 单键 E → 清空当前输入。
 *
 * 按键数即分组：2键=A–J、3键=K–T、4键=U–Y、5键=Z（均按字典序），便于记忆。
 * 轻声按用户约定以 1 声输入，不做特殊处理。
 *
 * 输出格式与方案1一致：拼音小写字母 + 声调数字（如 zhong1），
 * 可直接复用 [PinyinToHanzi] 转换与批量朗读。
 */
class ChordEngineV2 : InputScheme {

    override val id = "v2"
    override val displayName = "字母直接输入"

    // ═══════════════════════════════════════════════
    // 字母映射：和弦（排序后） → 拼音字母（小写）
    // ═══════════════════════════════════════════════
    private val letterMap: Map<String, String> = mapOf(
        // 2 键（10 个）A–J
        "AB" to "a", "AC" to "b", "AD" to "c", "AE" to "d", "BC" to "e",
        "BD" to "f", "BE" to "g", "CD" to "h", "CE" to "i", "DE" to "j",
        // 3 键（10 个）K–T
        "ABC" to "k", "ABD" to "l", "ABE" to "m", "ACD" to "n", "ACE" to "o",
        "ADE" to "p", "BCD" to "q", "BCE" to "r", "BDE" to "s", "CDE" to "t",
        // 4 键（5 个）U–Y
        "ABCD" to "u", "ABCE" to "v", "ABDE" to "w", "ACDE" to "x", "BCDE" to "y",
        // 5 键（1 个）Z
        "ABCDE" to "z"
    )

    // ═══════════════════════════════════════════════
    // 声调映射：单键 → 声调数字
    // ═══════════════════════════════════════════════
    private val toneMap: Map<String, Int> = mapOf(
        "A" to 1,  // 阴平（轻声也按 1 声输入）
        "B" to 2,  // 阳平
        "C" to 3,  // 上声
        "D" to 4   // 去声
    )

    /** 已拼出的字母缓冲，如 "zhong" */
    private var buffer = ""

    // ═══════════════════════════════════════════════
    // 阶段
    // ═══════════════════════════════════════════════

    override val stageId: String
        get() = if (buffer.isEmpty()) "letters" else "tone"

    override val stageLabel: String
        get() = if (buffer.isEmpty()) "拼字母" else "选声调"

    // ═══════════════════════════════════════════════
    // 公开 API
    // ═══════════════════════════════════════════════

    override fun processChord(chord: Set<String>): SchemeResult {
        val chordKey = chord.toList().sorted().joinToString("")
        if (chordKey.isEmpty()) {
            return SchemeResult("", buffer, false, null, stageLabel, stageId)
        }
        // 单键 E — 清空当前输入（由会话层执行清空）
        if (chordKey == "E") {
            return SchemeResult("清空", "", false, null, "拼字母", "letters", clearRequested = true)
        }
        // 单键 A–D — 声调，结束音节
        if (chordKey.length == 1) {
            val t = toneMap[chordKey]
            if (t == null || buffer.isEmpty()) {
                // 空缓冲时声调无效 — 忽略，保持当前阶段
                return SchemeResult("?", buffer, false, null, stageLabel, stageId)
            }
            val full = buffer + t.toString()
            buffer = ""
            return SchemeResult(t.toString(), full, true, null, "拼字母", "letters")
        }
        // 2–5 键 — 字母
        val letter = letterMap[chordKey]
        if (letter == null) {
            // 理论上 2~5 键组合已全部映射，兜底忽略
            return SchemeResult("?", buffer, false, null, stageLabel, stageId)
        }
        buffer += letter
        return SchemeResult(letter, buffer, false, null, stageLabel, stageId)
    }

    override fun previewChord(chord: Set<String>): String? {
        val chordKey = chord.toList().sorted().joinToString("")
        if (chordKey.isEmpty()) return null
        if (chordKey == "E") return "清空"
        if (chordKey.length == 1) {
            val t = toneMap[chordKey]
            return if (t == null || buffer.isEmpty()) "?" else t.toString()
        }
        return letterMap[chordKey] ?: "?"
    }

    // ═══════════════════════════════════════════════
    // 练习支持：和弦规划 + 专项题目表
    // ═══════════════════════════════════════════════

    /**
     * 打字练习规划：逐字母反查和弦 + 声调单键（如 zhong1 → z/h/o/n/g/1 六步）。
     * 含 ü 或 5 声的目标无法表达，返回 null。
     */
    override fun chordPlanFor(syllableTone: String): List<ChordStep>? {
        val tone = syllableTone.lastOrNull()?.digitToIntOrNull() ?: return null
        if (tone !in 1..4) return null   // v2 只有 1–4 声
        val pinyin = syllableTone.dropLast(1)
        if (pinyin.isEmpty()) return null

        val chordByLetter = letterMap.entries.associate { (k, v) -> v to k }
        val steps = mutableListOf<ChordStep>()
        for (ch in pinyin) {
            val letter = ch.lowercaseChar().toString()
            val chord = chordByLetter[letter] ?: return null   // ü 等无法表达
            steps.add(ChordStep(chord, letter))
        }
        val toneChord = toneMap.entries.firstOrNull { it.value == tone }?.key ?: return null
        steps.add(ChordStep(toneChord, tone.toString()))
        return steps
    }

    override fun drillItems(kind: DrillKind): List<DrillItem> = when (kind) {
        DrillKind.LETTER -> {
            val chordByLetter = letterMap.entries.associate { (k, v) -> v to k }
            ('a'..'z').map { c ->
                val letter = c.toString()
                val chord = chordByLetter[letter]
                if (chord == null) {
                    DrillItem(target = letter, subtitle = "无映射", steps = emptyList())
                } else {
                    DrillItem(
                        target = letter,
                        subtitle = "${chord.length}键",
                        steps = listOf(ChordStep(chord, "字母 $letter"))
                    )
                }
            }
        }
        DrillKind.TONE -> toneMap.map { (chord, t) ->
            DrillItem(
                target = t.toString(),
                subtitle = toneName(t),
                steps = listOf(ChordStep(chord, "声调 $t"))
            )
        }
        else -> emptyList()
    }

    override fun reset() {
        buffer = ""
    }

    override fun currentSyllable(): String = buffer

    /** 退格：逐字母删除缓冲末位 */
    override fun deleteLast(): Boolean {
        if (buffer.isEmpty()) return false
        buffer = buffer.dropLast(1)
        return true
    }
}
