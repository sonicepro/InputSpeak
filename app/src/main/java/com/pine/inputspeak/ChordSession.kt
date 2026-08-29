package com.pine.inputspeak

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.view.KeyEvent
import java.util.Locale
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * 全局共享的五键和弦会话单例。
 *
 * Activity 与无障碍服务共用同一份状态机 / TTS / 输出缓冲：
 * - Activity 前台时由 dispatchKeyEvent / 触摸键驱动（服务未接管时）
 * - 无障碍服务开启后由服务在任意界面驱动（服务先消费按键）
 * 两者通过 [onKey] 汇入，UI 通过 [state]（StateFlow）观察，天然无双重处理。
 *
 * 线程：按键事件与 TTS 回调均发生在主线程。
 */
data class SessionState(
    val outputText: String = "",
    val currentSyllable: String = "",
    val decodedInfo: String = "",
    val schemeId: String = "v2",
    val schemeDisplayName: String = "字母直接输入",
    val stageId: String = "letters",
    val stageLabel: String = "拼字母",
    val lastComplete: Boolean = false,
    val pressedKeys: Set<String> = emptySet(),
    /** 本次按压手势按下过的键（与最终提交的和弦一致，多指逐个松开时不变） */
    val formingChord: Set<String> = emptySet(),
    /** 按压中组合松开后将解码出的内容预览（如 "b"）；无按压时为空串 */
    val chordPreview: String = "",
    val instantMode: Boolean = true,
    /** 清空键行为：false=清空全部（默认）；true=退格（方案1五键全按 / 方案2单按E 触发时执行） */
    val clearActionBackspace: Boolean = false,
    val ttsInitialized: Boolean = false,
    val ttsStatus: String = "TTS: 初始化中…",
    val isSpeaking: Boolean = false,
    /** 全局监听总开关（持久化）。开 = 无障碍服务拦截 A–E；关 = 按键原样放行 */
    val globalListening: Boolean = false,
    /** 无障碍服务是否已连接（系统绑定成功） */
    val serviceConnected: Boolean = false
)

/** 物理按键 keyCode → 五键标识；非 A–E 返回 null。Activity 与服务共用。 */
fun mapChordKey(keyCode: Int): String? = when (keyCode) {
    KeyEvent.KEYCODE_A -> "A"
    KeyEvent.KEYCODE_B -> "B"
    KeyEvent.KEYCODE_C -> "C"
    KeyEvent.KEYCODE_D -> "D"
    KeyEvent.KEYCODE_E -> "E"
    else -> null
}

object ChordSession {

    private const val PREFS_NAME = "chord_prefs"
    private const val KEY_GLOBAL_LISTENING = "global_listening"
    private const val KEY_INPUT_SCHEME = "input_scheme"
    private const val KEY_CLEAR_ACTION = "clear_action"

    private val _state = MutableStateFlow(SessionState())
    val state: StateFlow<SessionState> = _state.asStateFlow()

    // ── 输入状态 ──
    private var scheme: InputScheme = ChordEngineV2()
    private val pressedKeys = mutableSetOf<String>()
    private var pendingChord: Set<String> = emptySet()
    private var outputText = ""
    private var currentSyllable = ""
    private var decodedInfo = ""
    private var lastComplete = false

    // ── TTS ──
    private var tts: TextToSpeech? = null

    // ── 全局开关 ──
    private var appContext: Context? = null
    private var prefs: android.content.SharedPreferences? = null
    private var initialized = false

    // ═══════════════════════════════════════════════
    // 生命周期
    // ═══════════════════════════════════════════════

    /** 幂等初始化：保存 applicationContext、加载总开关、预热 TTS。 */
    fun init(context: Context) {
        if (initialized) return
        initialized = true
        appContext = context.applicationContext
        prefs = appContext!!.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        // 默认方案：字母直接输入（v2）；用户手动切换后以持久化的选择为准
        scheme = createScheme(prefs!!.getString(KEY_INPUT_SCHEME, "v2") ?: "v2")
        _state.value = _state.value.copy(
            globalListening = prefs!!.getBoolean(KEY_GLOBAL_LISTENING, false),
            clearActionBackspace = prefs!!.getBoolean(KEY_CLEAR_ACTION, false),
            schemeId = scheme.id,
            schemeDisplayName = scheme.displayName,
            stageId = scheme.stageId,
            stageLabel = scheme.stageLabel
        )
        ensureTts()
    }

    fun setServiceConnected(connected: Boolean) {
        _state.value = _state.value.copy(serviceConnected = connected)
    }

    // ═══════════════════════════════════════════════
    // 全局监听开关
    // ═══════════════════════════════════════════════

    fun isGlobalListening(): Boolean = _state.value.globalListening

    fun setGlobalListening(on: Boolean) {
        _state.value = _state.value.copy(globalListening = on)
        prefs?.edit()?.putBoolean(KEY_GLOBAL_LISTENING, on)?.apply()
        appContext?.let { ListeningNotifier.update(it) }
    }

    fun setInstantMode(on: Boolean) {
        _state.value = _state.value.copy(instantMode = on)
    }

    /** 清空键行为设置：false=清空全部，true=退格。持久化保存。 */
    fun setClearActionBackspace(on: Boolean) {
        _state.value = _state.value.copy(clearActionBackspace = on)
        prefs?.edit()?.putBoolean(KEY_CLEAR_ACTION, on)?.apply()
    }

    // ═══════════════════════════════════════════════
    // 输入方案切换
    // ═══════════════════════════════════════════════

    /** 当前方案标识 */
    fun currentSchemeId(): String = scheme.id

    /**
     * 切换输入方案（"v1"=拼音编码 / "v2"=字母直接输入）。
     * 切换时丢弃未完成音节，已输出文本保留；选择持久化，重启后生效。
     */
    fun setScheme(id: String) {
        if (scheme.id == id) return
        scheme = createScheme(id)
        currentSyllable = ""
        decodedInfo = ""
        lastComplete = false
        pendingChord = emptySet()
        pressedKeys.clear()
        prefs?.edit()?.putString(KEY_INPUT_SCHEME, id)?.apply()
        push()
    }

    private fun createScheme(id: String): InputScheme = when (id) {
        "v1" -> ChordEngine()
        else -> ChordEngineV2()  // 默认（含未知 id 回退）
    }

    // ═══════════════════════════════════════════════
    // 按键输入（Activity 与服务共用入口）
    // ═══════════════════════════════════════════════

    /**
     * 键按下 / 抬起。
     * @param key "A".."E"
     * @param isDown true = 按下（ACTION_DOWN），false = 抬起（ACTION_UP）
     */
    fun onKey(key: String, isDown: Boolean) {
        if (isDown) {
            if (pressedKeys.add(key)) {
                pendingChord = pendingChord + key
                push()
            }
        } else {
            pressedKeys.remove(key)
            push()
            if (pressedKeys.isEmpty() && pendingChord.isNotEmpty()) {
                val chord = pendingChord
                pendingChord = emptySet()
                // 和弦完成 — 送入引擎（清空等规则由方案自行判定）
                val result = scheme.processChord(chord)
                if (result.clearRequested) {
                    // 清空键行为可配置：清空全部 / 退格
                    if (_state.value.clearActionBackspace) backspace() else clearAll()
                    return
                }
                decodedInfo = result.decoded
                currentSyllable = result.syllable
                lastComplete = result.complete
                if (result.complete) {
                    // 追加拼音+声调数字，如 zhong1
                    outputText += result.syllable
                    currentSyllable = ""
                    decodedInfo = ""
                    // 应用内遵循逐字/批量开关；全局监听时固定即时朗读
                    if (_state.value.instantMode || _state.value.globalListening) {
                        PinyinToHanzi.instance.convert(result.syllable)?.let { speak(it) }
                    }
                }
                push()
            }
        }
    }

    /** 清空全部（引擎 + 输出 + 当前音节），供五键全按与「✕ 清空」共用 */
    fun clearAll() {
        scheme.reset()
        outputText = ""
        currentSyllable = ""
        decodedInfo = ""
        lastComplete = false
        pendingChord = emptySet()
        pressedKeys.clear()
        push()
    }

    /** 退格：优先删除未完成输入的末位（V2 逐字母），否则整体取消音节，最后删除已输出字符 */
    fun backspace() {
        if (currentSyllable.isNotEmpty()) {
            if (scheme.deleteLast()) {
                currentSyllable = scheme.currentSyllable()
                decodedInfo = ""
            } else {
                scheme.reset()
                currentSyllable = ""
                decodedInfo = ""
                lastComplete = false
            }
        } else if (outputText.isNotEmpty()) {
            outputText = outputText.dropLast(1)
        }
        push()
    }

    /** 空格：丢弃未完成音节（如有），插入分词空格 */
    fun space() {
        if (currentSyllable.isNotEmpty()) {
            scheme.reset()
            currentSyllable = ""
            decodedInfo = ""
            lastComplete = false
        }
        outputText += " "
        push()
    }

    /** 批量模式「完成并朗读」：将所有拼音转汉字后朗读 */
    fun speakConverted() {
        if (outputText.isBlank()) return
        val regex = Regex("[a-zA-ZüÜ]+[1-5]")
        val hanziText = regex.replace(outputText) { match ->
            PinyinToHanzi.instance.convert(match.value.lowercase()) ?: match.value
        }
        speak(hanziText)
    }

    // ═══════════════════════════════════════════════
    // TTS
    // ═══════════════════════════════════════════════

    private fun ensureTts(): TextToSpeech? {
        tts?.let { return it }
        val ctx = appContext ?: return null
        val engineRef = TextToSpeech(ctx) { status ->
            val engine = tts ?: return@TextToSpeech
            if (status == TextToSpeech.SUCCESS) {
                val result = engine.setLanguage(Locale.CHINESE)
                if (result == TextToSpeech.LANG_MISSING_DATA ||
                    result == TextToSpeech.LANG_NOT_SUPPORTED
                ) {
                    engine.setLanguage(Locale.US)
                    updateTts { it.copy(ttsInitialized = true, ttsStatus = "TTS: 已就绪 (EN)") }
                } else {
                    updateTts { it.copy(ttsInitialized = true, ttsStatus = "TTS: 已就绪") }
                }
                engine.setSpeechRate(1.0f)
                engine.setPitch(1.0f)
                engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {
                        updateTts { it.copy(isSpeaking = true) }
                    }

                    override fun onDone(utteranceId: String?) {
                        updateTts { it.copy(isSpeaking = false, ttsStatus = "TTS: 已就绪") }
                    }

                    override fun onError(utteranceId: String?, errorCode: Int) {
                        updateTts { it.copy(isSpeaking = false, ttsStatus = "TTS: 出错 (code: $errorCode)") }
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        updateTts { it.copy(isSpeaking = false, ttsStatus = "TTS: 出错") }
                    }

                    override fun onStop(utteranceId: String?, interrupted: Boolean) {
                        updateTts {
                            it.copy(
                                isSpeaking = false,
                                ttsStatus = if (interrupted) "TTS: 已中断" else "TTS: 已就绪"
                            )
                        }
                    }
                })
            } else {
                updateTts { it.copy(ttsStatus = "TTS: 初始化失败 ($status)") }
            }
        }
        tts = engineRef
        return engineRef
    }

    /** 朗读文本（仅在 TTS 就绪时生效） */
    fun speak(text: String) {
        if (!_state.value.ttsInitialized || text.isBlank()) return
        updateTts { it.copy(ttsStatus = "朗读中…") }
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "chord_${System.currentTimeMillis()}")
    }

    private fun updateTts(transform: (SessionState) -> SessionState) {
        _state.value = transform(_state.value)
    }

    // ═══════════════════════════════════════════════
    // 状态推送
    // ═══════════════════════════════════════════════

    private fun push() {
        // 预览基于 pendingChord（本次手势按下过的键的并集），而非当前仍按住的键：
        // 多指逐个松开时预览保持不变，与最终提交的和弦一致。
        val chordPreview =
            if (pendingChord.isEmpty()) "" else (scheme.previewChord(pendingChord) ?: "")
        _state.value = _state.value.copy(
            outputText = outputText,
            currentSyllable = currentSyllable,
            decodedInfo = decodedInfo,
            schemeId = scheme.id,
            schemeDisplayName = scheme.displayName,
            stageId = scheme.stageId,
            stageLabel = scheme.stageLabel,
            lastComplete = lastComplete,
            pressedKeys = pressedKeys.toSet(),
            formingChord = pendingChord,
            chordPreview = chordPreview
        )
    }
}
