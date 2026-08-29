package com.pine.inputspeak

/**
 * 五键发声 — 方案1（拼音编码）核心引擎。
 *
 * 五键标记为 A B C D E，每次可同时按下任意组合（和弦）。
 * 采用四段式输入：声母 → 介音 → 韵基 → 声调。
 * 五键全按 = 清空全部（通过 [SchemeResult.clearRequested] 告知会话层执行）。
 *
 * 和弦总数: C(5,1)+C(5,2)+C(5,3)+C(5,4)+C(5,5) = 31 种。
 *
 * 用法：
 *   val engine = ChordEngine()
 *   val result = engine.processChord(setOf("A", "B"))  // 返回 SchemeResult
 *   engine.reset()  // 重置状态机
 */
class ChordEngine : InputScheme {

    override val id = "v1"
    override val displayName = "拼音编码"

    /** 输入阶段 */
    enum class Phase {
        /** 声母 — 等待声母和弦 */
        INITIAL,
        /** 介音 — 等待介音单键 */
        MEDIAL,
        /** 韵基 — 等待韵基和弦 */
        RHYME_BASE,
        /** 声调 — 等待声调单键 */
        TONE
    }

    // ── 内部状态 ──
    var phase: Phase = Phase.INITIAL
        private set

    override val stageId: String
        get() = when (phase) {
            Phase.INITIAL -> "initial"
            Phase.MEDIAL -> "medial"
            Phase.RHYME_BASE -> "rhyme"
            Phase.TONE -> "tone"
        }

    override val stageLabel: String
        get() = phaseLabel()

    private var initialConsonant = ""   // 声母
    private var medialKey = ""          // 介音键 (A/B/C/D)
    private var medialValue = ""        // 介音值 (""/"i"/"u"/"ü")
    private var rhymeBaseChord = ""     // 韵基和弦
    private var rhymeBaseValue = ""     // 韵基值
    private var tone = 0               // 声调 (1-5, 0=未设置)

    // ═══════════════════════════════════════════════
    // 声母映射：和弦 → 声母
    // ═══════════════════════════════════════════════
    private val initialMap: Map<String, String> = mapOf(
        // 唇音
        "A" to "b", "B" to "p", "AB" to "m", "C" to "f",
        // 舌尖中
        "D" to "d", "E" to "t", "AD" to "n", "AE" to "l",
        // 舌根音
        "BD" to "g", "BE" to "k", "DE" to "h",
        // 舌面音（三键）
        "ABC" to "j", "ABD" to "q", "ABE" to "x",
        // 翘舌音
        "CD" to "zh", "CE" to "ch", "CDE" to "sh", "BCD" to "r",
        // 平舌音
        "AC" to "z", "BC" to "c", "ACE" to "s",
        // 零声母 — A+D+E 三键
        "ADE" to ""
    )

    // ═══════════════════════════════════════════════
    // 介音映射：单键 → 介音值
    // ═══════════════════════════════════════════════
    private val medialMap: Map<String, String> = mapOf(
        "A" to "",    // 开口呼（无介音）
        "B" to "i",   // 齐齿呼
        "C" to "u",   // 合口呼
        "D" to "ü"    // 撮口呼
    )

    // ═══════════════════════════════════════════════
    // 韵基映射：和弦 → 韵基基础值
    // 注意：部分韵基需结合介音上下文才能确定最终韵母
    // ═══════════════════════════════════════════════
    private val rhymeBaseMap: Map<String, String> = mapOf(
        // 单韵母
        "A" to "a", "B" to "o", "C" to "e", "D" to "i", "E" to "u",
        // 复韵母
        "BD" to "ai", "BE" to "ei", "DE" to "ao",
        "CDE" to "ou",                                // CDE 在 i 介音下 → "iu"
        "BCE" to "ing",                               // BCE 在 i 介音下 → ing
        // 鼻韵母
        "AB" to "an", "AC" to "en",
        "BC" to "in",   // 自包含（已含 i 介音）
        "AD" to "un",   // 自包含（已含 u 介音）
        "AE" to "ün",   // 自包含（已含 ü 介音）
        "CD" to "ang", "CE" to "eng",
        "BCD" to "ong",
        // 特殊
        "ABCD" to "er", "ABCE" to "i"
    )

    // ═══════════════════════════════════════════════
    // 声调映射：单键 → 声调数字
    // ═══════════════════════════════════════════════
    private val toneMap: Map<String, Int> = mapOf(
        "A" to 1,  // 阴平（一声）
        "B" to 2,  // 阳平（二声）
        "C" to 3,  // 上声（三声）
        "D" to 4,  // 去声（四声）
        "E" to 5   // 轻声
    )

    // ═══════════════════════════════════════════════
    // 公开 API
    // ═══════════════════════════════════════════════

    /**
     * 处理一个和弦输入。
     * @param chord 按下的键集合，如 setOf("A", "B")
     * @return 处理结果
     */
    override fun processChord(chord: Set<String>): SchemeResult {
        val chordKey = chord.toList().sorted().joinToString("")
        if (chordKey.isEmpty()) {
            return SchemeResult("", currentSyllable(), false, null, stageLabel, stageId)
        }
        // 五键全按 — 清空全部（方案1 的规则，由会话层执行清空）
        if (chordKey == "ABCDE") {
            return SchemeResult("清空", "", false, null, "声母", "initial", clearRequested = true)
        }

        return when (phase) {
            Phase.INITIAL -> processInitial(chordKey)
            Phase.MEDIAL -> processMedial(chordKey)
            Phase.RHYME_BASE -> processRhymeBase(chordKey)
            Phase.TONE -> processTone(chordKey)
        }
    }

    /**
     * 只读预览：该键组合松开后将会解码出什么，不推进状态机。
     * 同一和弦在不同阶段含义不同，因此按当前阶段查表并模拟韵母解析。
     */
    override fun previewChord(chord: Set<String>): String? {
        val chordKey = chord.toList().sorted().joinToString("")
        if (chordKey.isEmpty()) return null
        // 五键全按 — 任意阶段都等于清空
        if (chordKey == "ABCDE") return "清空"
        return when (phase) {
            Phase.INITIAL -> {
                val shengmu = initialMap[chordKey]
                if (shengmu == null) "?" else shengmu.ifEmpty { "∅(零)" }
            }
            Phase.MEDIAL -> medialMap[chordKey]?.ifEmpty { "无介音" } ?: "?"
            Phase.RHYME_BASE -> {
                if (rhymeBaseMap[chordKey] == null) "?"
                else resolveVowelFor(medialValue, chordKey)
            }
            Phase.TONE -> toneMap[chordKey]?.toString() ?: "?"
        }
    }

    // ═══════════════════════════════════════════════
    // 练习支持：和弦规划 + 专项题目表
    // ═══════════════════════════════════════════════

    /**
     * 打字练习规划：把「拼音+声调」拆成 声母→介音→韵基→声调 四步和弦。
     * 用暴力模拟实现——枚举 声母×介音×韵基×声调 全部组合喂给临时引擎，
     * 产出与目标完全一致者入选，因此与输入规则永远一致（含零声母归一化）。
     */
    override fun chordPlanFor(syllableTone: String): List<ChordStep>? {
        val tone = syllableTone.lastOrNull()?.digitToIntOrNull() ?: return null
        if (tone !in 1..5) return null
        val pinyin = syllableTone.dropLast(1)
        if (pinyin.isEmpty()) return null

        val candidates = mutableListOf<List<ChordStep>>()
        for ((initChord, initial) in initialMap) {
            for ((medialChord, medial) in medialMap) {
                for ((rhymeChord, _) in rhymeBaseMap) {
                    for ((toneChord, t) in toneMap) {
                        if (t != tone) continue
                        val sim = ChordEngine()
                        sim.processChord(chordStringToKeys(initChord))
                        sim.processChord(chordStringToKeys(medialChord))
                        sim.processChord(chordStringToKeys(rhymeChord))
                        val r = sim.processChord(chordStringToKeys(toneChord))
                        if (r.complete && r.syllable == syllableTone) {
                            val vowel = resolveVowelFor(medial, rhymeChord)
                            candidates.add(
                                listOf(
                                    ChordStep(initChord, initial.ifEmpty { "零声母" }),
                                    ChordStep(medialChord, if (medial.isEmpty()) "无介音" else "介音 $medial"),
                                    ChordStep(rhymeChord, "韵基 $vowel"),
                                    ChordStep(toneChord, tone.toString())
                                )
                            )
                        }
                    }
                }
            }
        }
        if (candidates.isEmpty()) return null
        // 多解确定性偏好：
        // 1) 翘舌/平舌声母后的 i 韵母 → 舌尖元音特例 ABCE（如 shi）；
        // 2) 同一韵母可自包含（无介音）输入时优先无介音路线（如 in=BC、un=AD）；
        // 3) 其余按映射表插入序取首个（如普通 i 优先 D）。
        val retroflex = setOf("zh", "ch", "sh", "r", "z", "c", "s")
        return candidates.maxWithOrNull(compareBy { plan ->
            var score = 0
            if (plan[1].chord == "A") score += 1                     // 无介音路线优先
            if (plan[0].label in retroflex && plan[2].chord == "ABCE") score += 2
            score
        })
    }

    override fun drillItems(kind: DrillKind): List<DrillItem> = when (kind) {
        DrillKind.INITIAL -> initialMap.map { (chord, initial) ->
            DrillItem(
                target = initial.ifEmpty { "零声母" },
                subtitle = initialGroup(initial),
                steps = listOf(ChordStep(chord, initial.ifEmpty { "零声母" }))
            )
        }
        DrillKind.FINAL -> finalDrillItems()
        DrillKind.TONE -> toneMap.map { (chord, t) ->
            DrillItem(
                target = t.toString(),
                subtitle = toneName(t),
                steps = listOf(ChordStep(chord, toneName(t)))
            )
        }
        else -> emptyList()
    }

    /** 声母发音部位分组（练习副标题） */
    private fun initialGroup(initial: String): String = when (initial) {
        "" -> "零声母"
        "b", "p", "m", "f" -> "唇音"
        "d", "t", "n", "l" -> "舌尖中"
        "g", "k", "h" -> "舌根音"
        "j", "q", "x" -> "舌面音"
        "zh", "ch", "sh", "r" -> "翘舌音"
        else -> "平舌音"   // z, c, s
    }

    /**
     * 介音韵母练习题目表：枚举 介音×韵基 组合，用标准韵母白名单过滤无效组合
     * （如 iai、uao），首个命中即定案——自包含韵母（in/un/ün/ing…）因此走无介音路线。
     * 白名单即标准拼音韵母表（不含舌尖元音 -i：它依赖声母，交由打字练习覆盖）。
     */
    private fun finalDrillItems(): List<DrillItem> {
        val validFinals = setOf(
            // 开口呼
            "a", "o", "e", "i", "u", "ai", "ei", "ao", "ou",
            "an", "en", "in", "un", "ün", "ang", "eng", "ong", "er",
            // 齐齿呼
            "ia", "ie", "iao", "iu", "ian", "iang", "ing", "iong",
            // 合口呼
            "ua", "uo", "uai", "ui", "uan", "uang", "ueng",
            // 撮口呼
            "üe", "üan"
        )
        val claimed = linkedMapOf<String, DrillItem>()
        for ((medialChord, medial) in medialMap) {
            for ((rhymeChord, _) in rhymeBaseMap) {
                val vowel = resolveVowelFor(medial, rhymeChord)
                if (vowel !in validFinals || claimed.containsKey(vowel)) continue
                val hu = when (medial) {
                    "" -> "开口呼"
                    "i" -> "齐齿呼"
                    "u" -> "合口呼"
                    else -> "撮口呼"
                }
                claimed[vowel] = DrillItem(
                    target = vowel,
                    subtitle = hu,
                    steps = listOf(
                        ChordStep(medialChord, if (medial.isEmpty()) "无介音" else "介音 $medial"),
                        ChordStep(rhymeChord, "韵基 $vowel")
                    )
                )
            }
        }
        return claimed.values.toList()
    }

    /** 重置状态机，开始新音节 */
    override fun reset() {
        phase = Phase.INITIAL
        initialConsonant = ""
        medialKey = ""
        medialValue = ""
        rhymeBaseChord = ""
        rhymeBaseValue = ""
        tone = 0
    }

    /** 当前已累积的拼音字符串 */
    override fun currentSyllable(): String {
        if (initialConsonant.isEmpty() && rhymeBaseValue.isEmpty()) return ""
        val vowel = resolveVowel()
        var syl = initialConsonant + vowel
        // 零声母归一化，保持与 processTone 一致
        if (initialConsonant.isEmpty()) {
            syl = normalizeZeroInitial(syl)
        }
        return syl
    }

    // ═══════════════════════════════════════════════
    // 阶段处理
    // ═══════════════════════════════════════════════

    private fun processInitial(key: String): SchemeResult {
        val shengmu = initialMap[key]
        if (shengmu == null) {
            // 无效和弦 — 忽略，保持在 INITIAL 阶段
            return SchemeResult("?", "", false, null, stageLabel, stageId)
        }
        initialConsonant = shengmu
        phase = Phase.MEDIAL
        return SchemeResult(shengmu.ifEmpty { "∅(零)" }, shengmu, false, null, stageLabel, stageId)
    }

    private fun processMedial(key: String): SchemeResult {
        val medial = medialMap[key]
        if (medial == null) {
            return SchemeResult("?", currentSyllable(), false, null, stageLabel, stageId)
        }
        medialKey = key
        medialValue = medial
        phase = Phase.RHYME_BASE
        return SchemeResult(
            medial.ifEmpty { "无介音" },
            currentSyllable(),
            false, null,
            stageLabel, stageId
        )
    }

    private fun processRhymeBase(key: String): SchemeResult {
        val base = rhymeBaseMap[key]
        if (base == null) {
            return SchemeResult("?", currentSyllable(), false, null, stageLabel, stageId)
        }
        rhymeBaseChord = key
        rhymeBaseValue = base
        phase = Phase.TONE
        val vowel = resolveVowel()
        return SchemeResult(
            vowel,
            initialConsonant + vowel,
            false, null,
            stageLabel, stageId
        )
    }

    private fun processTone(key: String): SchemeResult {
        val t = toneMap[key]
        if (t == null) {
            return SchemeResult("?", currentSyllable(), false, null, stageLabel, stageId)
        }
        tone = t
        val vowel = resolveVowel()
        var fullSyllable = initialConsonant + vowel
        // 零声母拼音归一化: i→yi, u→wu, ü→yu 等
        if (initialConsonant.isEmpty()) {
            fullSyllable = normalizeZeroInitial(fullSyllable)
        }
        // 拼音末尾追加声调数字，如 zhong1, ni3 — 不自动转汉字
        val syllableWithTone = fullSyllable + t.toString()

        // 自动重置，准备下一个音节
        phase = Phase.INITIAL
        initialConsonant = ""
        medialKey = ""
        medialValue = ""
        rhymeBaseChord = ""
        rhymeBaseValue = ""
        tone = 0

        return SchemeResult(
            t.toString(),
            syllableWithTone,
            true,
            null,  // 不自动转汉字 — 由 UI 层决定何时转换
            "完成 ✓",
            "initial"
        )
    }

    // ═══════════════════════════════════════════════
    // 韵母解析（介音 + 韵基 → 最终韵母）
    // ═══════════════════════════════════════════════

    /**
     * 根据当前介音和韵基和弦，解析最终韵母。
     * 处理上下文相关的歧义（如 DE 在开口呼 → "ao"，在齐齿呼 → "ing"）。
     */
    private fun resolveVowel(): String {
        if (rhymeBaseChord.isEmpty()) return ""
        return resolveVowelFor(medialValue, rhymeBaseChord)
    }

    /**
     * 只读解析：给定介音与韵基和弦，返回最终韵母。
     * 与 [resolveVowel] 同规则，但不依赖当前韵基状态 — 供 [previewChord] 复用。
     */
    private fun resolveVowelFor(medial: String, key: String): String = when (medial) {
        "" -> resolveOpenMouth(key)
        "i" -> resolveIMedial(key)
        "u" -> resolveUMedial(key)
        "ü" -> resolveUmlautMedial(key)
        else -> rhymeBaseMap[key] ?: ""
    }

    /** 开口呼：韵基即韵母（含 in/un/ün 等自包含韵基） */
    private fun resolveOpenMouth(key: String): String = when (key) {
        // 单韵母
        "A" -> "a"; "B" -> "o"; "C" -> "e"; "D" -> "i"; "E" -> "u"
        // 复韵母
        "BD" -> "ai"; "BE" -> "ei"; "DE" -> "ao"; "CDE" -> "ou"
        // 鼻韵母（含自包含）
        "AB" -> "an"; "AC" -> "en"
        "BC" -> "in"    // in = i+n，自包含
        "AD" -> "un"    // un = u+n，自包含
        "AE" -> "ün"    // ün = ü+n，自包含
        "CD" -> "ang"; "CE" -> "eng"
        "BCD" -> "ong"
        // 特殊
        "ABCD" -> "er"; "ABCE" -> "i"
        else -> rhymeBaseMap[key] ?: ""
    }

    /** 齐齿呼（i 介音）：介音 i + 韵基 */
    private fun resolveIMedial(key: String): String = when (key) {
        "A" -> "ia"
        "C" -> "ie"
        "DE" -> "iao"      // i + ao → iao
        "CDE" -> "iu"       // i + ou → iu
        "BCE" -> "ing"      // i + ng → ing
        "AB" -> "ian"
        "CD" -> "iang"
        "BCD" -> "iong"
        // 自包含韵基（in）不应在 i 介音后出现，但做兼容处理
        "BC" -> "in"
        else -> "i" + (rhymeBaseMap[key] ?: "")
    }

    /** 合口呼（u 介音）：介音 u + 韵基 */
    private fun resolveUMedial(key: String): String = when (key) {
        "A" -> "ua"
        "B" -> "uo"
        "BD" -> "uai"
        "BE" -> "ui"       // u + ei → ui
        "AB" -> "uan"
        "AC" -> "un"       // u + en → un
        "CD" -> "uang"
        "BCD" -> "ong"     // u + ng → ong（zhong 亦可走 u 介音路线）
        // 自包含
        "AD" -> "un"
        else -> "u" + (rhymeBaseMap[key] ?: "")
    }

    /** 撮口呼（ü 介音）：介音 ü + 韵基 */
    private fun resolveUmlautMedial(key: String): String = when (key) {
        "C" -> "üe"
        "AB" -> "üan"
        // 自包含
        "AE" -> "ün"
        else -> "ü" + (rhymeBaseMap[key] ?: "")
    }

    // ═══════════════════════════════════════════════
    // 辅助方法
    // ═══════════════════════════════════════════════

    /** 零声母拼音归一化：i→yi, u→wu, ü→yu 等标准拼写规则 */
    private fun normalizeZeroInitial(raw: String): String {
        return when {
            // i 行
            raw == "i" -> "yi"
            raw.startsWith("ia") -> "y" + raw.drop(1)  // ia→ya, ian→yan, iang→yang, iao→yao
            raw == "ie" -> "ye"
            raw == "iu" -> "you"
            raw == "in" -> "yin"
            raw == "ing" -> "ying"
            raw == "iong" -> "yong"
            // u 行
            raw == "u" -> "wu"
            raw.startsWith("ua") -> "w" + raw.drop(1)  // ua→wa, uai→wai, uan→wan, uang→wang
            raw == "uo" -> "wo"
            raw == "ui" -> "wei"
            raw == "un" -> "wen"
            raw == "ueng" -> "weng"
            // ü 行
            raw == "ü" -> "yu"
            raw == "üe" -> "yue"
            raw == "üan" -> "yuan"
            raw == "ün" -> "yun"
            else -> raw
        }
    }

    private fun phaseLabel(): String = when (phase) {
        Phase.INITIAL -> "声母"
        Phase.MEDIAL -> "介音"
        Phase.RHYME_BASE -> "韵基"
        Phase.TONE -> "声调"
    }

    private fun toneLabel(t: Int): String = when (t) {
        1 -> "ˉ(阴平)"
        2 -> "ˊ(阳平)"
        3 -> "ˇ(上声)"
        4 -> "ˋ(去声)"
        5 -> "·(轻声)"
        else -> "?"
    }
}
