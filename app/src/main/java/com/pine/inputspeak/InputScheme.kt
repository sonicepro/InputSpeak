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
}
