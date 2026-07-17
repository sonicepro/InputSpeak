package com.pine.inputspeak

import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.key.*
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pine.inputspeak.ui.theme.InputSpeakTheme
import java.util.Locale

class ButtonListActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            InputSpeakTheme {
                ChordInputScreen()
            }
        }
    }
}

@Composable
fun ChordInputScreen() {
    val context = LocalContext.current

    // ── 和弦检测状态 ──
    val pressedKeys = remember { mutableStateListOf<String>() }
    var pendingChord by remember { mutableStateOf<Set<String>>(emptySet()) }

    // ── 引擎状态 ──
    val engine = remember { ChordEngine() }
    var outputText by remember { mutableStateOf("") }
    var currentSyllable by remember { mutableStateOf("") }
    var decodedInfo by remember { mutableStateOf("") }
    var phaseLabel by remember { mutableStateOf("声母") }
    var lastComplete by remember { mutableStateOf(false) }

    // ── TTS 状态 ──
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    var ttsInitialized by remember { mutableStateOf(false) }
    var ttsStatus by remember { mutableStateOf("TTS: 初始化中…") }
    var isSpeaking by remember { mutableStateOf(false) }

    // ── 模式切换: true = 每输入完一个音节立即朗读, false = 点"完成"批量朗读 ──
    var instantMode by remember { mutableStateOf(true) }

    // ── 拼音→汉字 转换 ──
    fun convertPinyinInText(text: String): String {
        val regex = Regex("[a-zA-ZüÜ]+[1-5]")
        return regex.replace(text) { match ->
            PinyinToHanzi.instance.convert(match.value.lowercase()) ?: match.value
        }
    }

    // ── TTS 朗读 ──
    fun speakHanzi(text: String) {
        if (ttsInitialized && text.isNotBlank()) {
            ttsStatus = "朗读中…"
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "chord_${System.currentTimeMillis()}")
        }
    }

    // ── 和弦处理 ──
    fun onKeyDown(key: String) {
        if (!pressedKeys.contains(key)) {
            pressedKeys.add(key)
            pendingChord = pendingChord + key
        }
    }

    fun onKeyUp(key: String) {
        pressedKeys.remove(key)
        if (pressedKeys.isEmpty() && pendingChord.isNotEmpty()) {
            // 和弦完成 — 送入引擎
            val result = engine.processChord(pendingChord)
            decodedInfo = result.decoded
            phaseLabel = result.phaseLabel
            currentSyllable = result.syllable
            lastComplete = result.complete
            if (result.complete) {
                // 追加拼音+声调数字，如 zhong1
                outputText += result.syllable
                currentSyllable = ""
                decodedInfo = ""
                // 即时模式: 单个音节立即转汉字并朗读
                if (instantMode) {
                    val hanzi = PinyinToHanzi.instance.convert(result.syllable)
                    if (hanzi != null) {
                        speakHanzi(hanzi)
                    }
                }
            }
            pendingChord = emptySet()
        }
    }

    fun onBackspace() {
        if (currentSyllable.isNotEmpty()) {
            // 正在输入音节 — 取消当前音节
            engine.reset()
            currentSyllable = ""
            decodedInfo = ""
            phaseLabel = "声母"
            lastComplete = false
        } else if (outputText.isNotEmpty()) {
            // 删除最后一个汉字
            outputText = outputText.dropLast(1)
        }
    }

    fun onClear() {
        engine.reset()
        outputText = ""
        currentSyllable = ""
        decodedInfo = ""
        phaseLabel = "声母"
        lastComplete = false
    }

    fun onSpace() {
        // 空格 — 丢弃未完成的音节（如有），插入分词空格
        if (currentSyllable.isNotEmpty()) {
            engine.reset()
            currentSyllable = ""
            decodedInfo = ""
            phaseLabel = "声母"
        }
        outputText += " "
    }

    fun onFinish() {
        // 批量模式: 将所有拼音转汉字后朗读
        if (outputText.isBlank()) return
        val hanziText = convertPinyinInText(outputText)
        speakHanzi(hanziText)
    }

    // ── TTS 生命周期 ──
    DisposableEffect(Unit) {
        var ttsEngine: TextToSpeech? = null
        ttsEngine = TextToSpeech(context) { status ->
            val ttsRef = ttsEngine ?: return@TextToSpeech
            if (status == TextToSpeech.SUCCESS) {
                ttsInitialized = true
                val result = ttsRef.setLanguage(Locale.CHINESE)
                if (result == TextToSpeech.LANG_MISSING_DATA ||
                    result == TextToSpeech.LANG_NOT_SUPPORTED
                ) {
                    ttsRef.setLanguage(Locale.US)
                    ttsStatus = "TTS: 已就绪 (EN)"
                } else {
                    ttsStatus = "TTS: 已就绪"
                }
                ttsRef.setSpeechRate(1.0f)
                ttsRef.setPitch(1.0f)
                ttsRef.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) { isSpeaking = true }
                    override fun onDone(utteranceId: String?) {
                        isSpeaking = false
                        ttsStatus = "TTS: 已就绪"
                    }
                    override fun onError(utteranceId: String?, errorCode: Int) {
                        isSpeaking = false
                        ttsStatus = "TTS: 出错 (code: $errorCode)"
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        isSpeaking = false
                        ttsStatus = "TTS: 出错"
                    }
                    override fun onStop(utteranceId: String?, interrupted: Boolean) {
                        isSpeaking = false
                        ttsStatus = if (interrupted) "TTS: 已中断" else "TTS: 已就绪"
                    }
                })
            } else {
                ttsStatus = "TTS: 初始化失败 ($status)"
            }
        }
        tts = ttsEngine
        onDispose { ttsEngine.shutdown() }
    }

    // ── 键盘焦点 ──
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(Unit) { focusRequester.requestFocus() }

    // ── UI ──
    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .focusRequester(focusRequester)
                .onPreviewKeyEvent { event ->
                    val keyName = when (event.key) {
                        Key.A -> "A"
                        Key.B -> "B"
                        Key.C -> "C"
                        Key.D -> "D"
                        Key.E -> "E"
                        else -> null
                    }
                    if (keyName != null) {
                        when (event.type) {
                            KeyEventType.KeyDown -> onKeyDown(keyName)
                            KeyEventType.KeyUp -> onKeyUp(keyName)
                            else -> {}
                        }
                        true
                    } else {
                        false
                    }
                },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ── 标题 ──
            Text(
                text = "🎹 五键和弦拼音输入法",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            // ── 输出文本区 ──
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(0.3f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp)
                ) {
                    if (outputText.isEmpty() && currentSyllable.isEmpty()) {
                        Text(
                            text = "请按下按键组合开始输入...",
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            fontSize = 16.sp
                        )
                    } else {
                        // 已输出的拼音+声调
                        if (outputText.isNotEmpty()) {
                            Text(
                                text = outputText,
                                fontSize = 22.sp,
                                fontFamily = FontFamily.Default,
                                lineHeight = 30.sp
                            )
                        }
                        // 当前正在输入的拼音（高亮显示）
                        if (currentSyllable.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = currentSyllable,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        // 已完成音节的结果
                        if (lastComplete && currentSyllable.isEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = decodedInfo,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // ── TTS 状态 + 模式切换 ──
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // TTS 状态
                Surface(
                    color = if (ttsInitialized)
                        MaterialTheme.colorScheme.primaryContainer
                    else
                        MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = ttsStatus,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        fontSize = 12.sp,
                        color = if (ttsInitialized)
                            MaterialTheme.colorScheme.onPrimaryContainer
                        else
                            MaterialTheme.colorScheme.onErrorContainer
                    )
                }
                // 模式切换开关
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (instantMode) "逐字" else "批量",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Switch(
                        checked = instantMode,
                        onCheckedChange = { instantMode = it },
                        modifier = Modifier.height(28.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // ── 状态指示器 + 和弦显示（固定高度，不因显示/隐藏而移位）──
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 当前阶段
                Surface(
                    color = when (engine.phase) {
                        ChordEngine.Phase.INITIAL -> MaterialTheme.colorScheme.primaryContainer
                        ChordEngine.Phase.MEDIAL -> MaterialTheme.colorScheme.secondaryContainer
                        ChordEngine.Phase.RHYME_BASE -> MaterialTheme.colorScheme.tertiaryContainer
                        ChordEngine.Phase.TONE -> MaterialTheme.colorScheme.errorContainer
                    },
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "阶段: $phaseLabel",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                // 和弦按下提示 / 解码信息（固定区域，始终占位）
                if (pressedKeys.isNotEmpty()) {
                    val chordLabel = pressedKeys.toList().sorted().joinToString("+")
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "和弦: $chordLabel",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                } else if (decodedInfo.isNotEmpty()) {
                    Text(
                        text = "→ $decodedInfo",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                // 否则留空保持布局稳定
            }

            Spacer(modifier = Modifier.height(12.dp))

            // ── 和弦按键区: A–E 竖向顺序排列 ──
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val keys = listOf("A", "B", "C", "D", "E")
                    keys.forEach { key ->
                        ChordKey(
                            label = key,
                            isPressed = pressedKeys.contains(key),
                            onKeyDown = { onKeyDown(key) },
                            onKeyUp = { onKeyUp(key) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // ── 控制按钮 ──
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onBackspace() },
                    modifier = Modifier.weight(1f),
                    enabled = outputText.isNotEmpty() || currentSyllable.isNotEmpty()
                ) {
                    Text("⌫ 退格")
                }
                OutlinedButton(
                    onClick = { onSpace() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("␣ 空格")
                }
                OutlinedButton(
                    onClick = { onClear() },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    enabled = outputText.isNotEmpty() || currentSyllable.isNotEmpty()
                ) {
                    Text("✕ 清空")
                }
            }

            // ── 批量模式: "完成并朗读" 按钮 ──
            if (!instantMode) {
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = { onFinish() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    enabled = ttsInitialized && !isSpeaking && outputText.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text(
                        text = if (isSpeaking) "朗读中…" else "🔊 完成并朗读",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // ── 提示 ──
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "多指同时按下多个键组成和弦 · 声母→介音→韵基→声调 · 输出拼音+数字如 zhong1",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                textAlign = TextAlign.Center,
                lineHeight = 15.sp
            )
        }
    }
}

// ═══════════════════════════════════════════════
// 和弦按键组件
// 使用 Surface + awaitPointerEventScope 实现多指同时按下检测
// ═══════════════════════════════════════════════

@Composable
fun ChordKey(
    label: String,
    isPressed: Boolean,
    onKeyDown: (String) -> Unit,
    onKeyUp: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    // 根据按键分配颜色
    val keyColor = when (label) {
        "A" -> Color(0xFF4CAF50)  // 绿色
        "B" -> Color(0xFF2196F3)  // 蓝色
        "C" -> Color(0xFFFF9800)  // 橙色
        "D" -> Color(0xFFE91E63)  // 粉色
        "E" -> Color(0xFF9C27B0)  // 紫色
        else -> MaterialTheme.colorScheme.primary
    }

    val elevation = if (isPressed) 2.dp else 6.dp
    val bgColor = if (isPressed) keyColor.copy(alpha = 0.5f) else keyColor

    Surface(
        modifier = modifier
            .height(56.dp)
            .shadow(elevation, RoundedCornerShape(12.dp))
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .pointerInput(label) {
                awaitPointerEventScope {
                    while (true) {
                        // 等待手指按下
                        val downEvent = awaitPointerEvent(PointerEventPass.Initial)
                        val downChange = downEvent.changes.firstOrNull()
                        if (downChange != null && downChange.pressed) {
                            onKeyDown(label)
                            downChange.consume()

                            // 等待手指抬起
                            var released = false
                            while (!released) {
                                val upEvent = awaitPointerEvent(PointerEventPass.Initial)
                                val upChange = upEvent.changes.firstOrNull()
                                if (upChange != null && !upChange.pressed) {
                                    released = true
                                    upChange.consume()
                                } else {
                                    // 仍按下 — 消费事件，继续等待
                                    upEvent.changes.forEach { it.consume() }
                                }
                            }
                            onKeyUp(label)
                        }
                    }
                }
            },
        shape = RoundedCornerShape(12.dp),
        color = bgColor
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}
