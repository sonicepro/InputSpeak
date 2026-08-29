package com.pine.inputspeak

/**
 * 输入方案通用结果 — 方案1（拼音编码）与方案2（字母直接输入）的统一返回类型。
 *
 * @param decoded 本次和弦解码出的内容（拼音片段 / 字母 / 声调数字）
 * @param syllable 当前已累积的输入（方案1=拼音音节，方案2=字母缓冲）
 * @param complete 音节是否已完整（可追加到输出文本）
 * @param hanzi 若音节完整，对应的汉字；当前恒为 null（转换由 UI 层决定）
 * @param stageLabel 当前阶段中文标签
 * @param stageId 阶段标识（供 UI 配色）：v1=initial/medial/rhyme/tone；v2=letters/tone
 * @param clearRequested 是否请求清空全部输入（v1=五键全按；v2=单按 E），由会话层执行
 */
data class SchemeResult(
    val decoded: String,
    val syllable: String,
    val complete: Boolean,
    val hanzi: String?,
    val stageLabel: String,
    val stageId: String,
    val clearRequested: Boolean = false
)

/**
 * 练习用：某一步该按的和弦及该步含义。
 * chord 为排序后的键串（如 "CD"），与按键顺序无关；label 为该步含义（如 "zh"、"介音 u"、"韵基 ong"、"1"）。
 */
data class ChordStep(
    val chord: String,
    val label: String
)

/**
 * 练习用：一道题。target 为显示目标（如 "b"、"ian"、"zhong1"），
 * subtitle 为附加说明（发音部位 / 呼类 / 声调名 / 键数），steps 为逐步和弦。
 */
data class DrillItem(
    val target: String,
    val subtitle: String = "",
    val steps: List<ChordStep>
)

/** 练习类型 */
enum class DrillKind {
    /** 字母练习（方案2）：a–z → 和弦 */
    LETTER,
    /** 声母练习（方案1）：22 个声母（含零声母）→ 和弦 */
    INITIAL,
    /** 介音韵母练习（方案1）：介音键 + 韵基和弦 */
    FINAL,
    /** 声调练习（方案1）：1–4 声 + 轻声 → 单键 */
    TONE,
    /** 打字练习（两方案通用）：完整音节逐段输入 */
    WORD
}

/** 声调数字 → 中文名（练习副标题用） */
fun toneName(t: Int): String = when (t) {
    1 -> "阴平(1声)"
    2 -> "阳平(2声)"
    3 -> "上声(3声)"
    4 -> "去声(4声)"
    5 -> "轻声"
    else -> "?"
}

/** 和弦字符串 → 键集合（内部工具，两引擎共用） */
internal fun chordStringToKeys(chord: String): Set<String> = chord.map { it.toString() }.toSet()

/**
 * 输入方案接口 — 五键和弦输入法的可切换规则。
 *
 * [ChordEngine]（方案1）与 [ChordEngineV2]（方案2）都实现该接口，
 * 由 [ChordSession] 持有一个当前方案并路由所有按键输入。
 * 触摸键、物理键、无障碍服务共用同一条分发链路，方案对所有输入源统一生效。
 */
interface InputScheme {
    /** 方案标识："v1" / "v2" */
    val id: String

    /** 方案显示名，用于 UI */
    val displayName: String

    /** 当前阶段标识（供 UI 配色） */
    val stageId: String

    /** 当前阶段中文标签 */
    val stageLabel: String

    /** 处理一个和弦（按键集合，键名 A–E，与顺序无关） */
    fun processChord(chord: Set<String>): SchemeResult

    /**
     * 只读预览：该键组合松开后将会解码出什么（如 A+C → b）。
     * 不修改任何内部状态，供 UI 在按键尚未松开时实时显示；无法预览时返回 null。
     */
    fun previewChord(chord: Set<String>): String? = null

    /** 重置方案状态，开始新输入 */
    fun reset()

    /** 当前已累积的输入 */
    fun currentSyllable(): String

    /** 删除未完成输入的末位；返回 true 表示已处理。默认不支持（整体撤销）。 */
    fun deleteLast(): Boolean = false

    /**
     * 打字练习规划：把「拼音+声调」（如 "zhong1"）拆成本方案下逐步应按的和弦
     * （v1=声母/介音/韵基/声调四步；v2=逐字母+声调）。
     * 方案无法表达的目标（如 v2 的 ü 韵母、5 声）返回 null。
     */
    fun chordPlanFor(syllableTone: String): List<ChordStep>? = null

    /** 专项练习题目表（LETTER/INITIAL/FINAL/TONE）；方案不支持的专项返回空列表。 */
    fun drillItems(kind: DrillKind): List<DrillItem> = emptyList()
}
