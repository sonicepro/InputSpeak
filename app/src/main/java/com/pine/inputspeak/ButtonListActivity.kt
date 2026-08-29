package com.pine.inputspeak

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.pine.inputspeak.ui.theme.InputSpeakTheme

class ButtonListActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ChordSession.init(this)
        // 应用打开时同步一次前台服务/通知状态（补上前台服务因后台启动限制失败时的降级缺口）
        ListeningNotifier.update(this)
        enableEdgeToEdge()
        setContent {
            InputSpeakTheme {
                ChordInputScreen()
            }
        }
    }

    // ── 物理键盘 A–E ──
    // 无障碍服务开启且「全局监听」打开时，按键已被服务在系统层消费，不会到达这里；
    // 其余情况（服务未开启 / 监听暂停）由 Activity 兜底处理应用内输入。
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val key = mapChordKey(event.keyCode) ?: return super.dispatchKeyEvent(event)
        if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount > 0) return true
        ChordSession.onKey(key, event.action == KeyEvent.ACTION_DOWN)
        return true
    }
}

/** 是否已加入电池优化白名单（= 允许后台运行）。API 23 以下默认视为允许。 */
fun isIgnoringBatteryOptimizations(context: Context): Boolean {
    val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
    return if (Build.VERSION.SDK_INT >= 23) pm.isIgnoringBatteryOptimizations(context.packageName) else true
}

/** 打开系统「忽略电池优化」请求弹窗；个别设备不支持时退到应用详情页。 */
fun requestIgnoreBatteryOptimizations(context: Context) {
    if (Build.VERSION.SDK_INT < 23) return
    try {
        val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS)
        intent.data = Uri.parse("package:" + context.packageName)
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        try {
            val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
            fallback.data = Uri.parse("package:" + context.packageName)
            context.startActivity(fallback)
        } catch (_: ActivityNotFoundException) {
            // 无可用设置界面，忽略
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChordInputScreen() {
    val context = LocalContext.current
    val state by ChordSession.state.collectAsState()

    // ── 设置页全屏显示：打开时整页替换输入界面 ──
    var showSettings by remember { mutableStateOf(false) }
    if (showSettings) {
        SettingsScreen(onBack = { showSettings = false })
        return
    }

    val clearWord = if (state.clearActionBackspace) "退格" else "清空"

    // ── UI ──
    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // ── 菜单栏：标题 + 设置入口 ──
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "🎹 五键发声",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = {
                        context.startActivity(Intent(context, PracticeActivity::class.java))
                    }) {
                        Text("🎯", fontSize = 22.sp)
                    }
                    IconButton(onClick = { showSettings = true }) {
                        Text("⚙", fontSize = 22.sp)
                    }
                }
            }

            // ── 输出文本区 ──
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp)
                ) {
                    if (state.outputText.isEmpty() && state.currentSyllable.isEmpty()) {
                        Text(
                            text = "请按下按键组合开始输入...",
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                            fontSize = 16.sp
                        )
                    } else {
                        // 已输出的拼音+声调
                        if (state.outputText.isNotEmpty()) {
                            Text(
                                text = state.outputText,
                                fontSize = 22.sp,
                                fontFamily = FontFamily.Default,
                                lineHeight = 30.sp
                            )
                        }
                        // 当前正在输入的拼音（高亮显示）
                        if (state.currentSyllable.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = state.currentSyllable,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                        // 已完成音节的结果
                        if (state.lastComplete && state.currentSyllable.isEmpty()) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = state.decodedInfo,
                                fontSize = 14.sp,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // ── TTS 状态 + 当前方案 ──
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // TTS 状态
                Surface(
                    color = if (state.ttsInitialized)
                        MaterialTheme.colorScheme.primaryContainer
                    else
                        MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = state.ttsStatus,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        fontSize = 12.sp,
                        color = if (state.ttsInitialized)
                            MaterialTheme.colorScheme.onPrimaryContainer
                        else
                            MaterialTheme.colorScheme.onErrorContainer
                    )
                }
                // 当前方案（在 ⚙ 设置面板中切换）
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = "方案: ${state.schemeDisplayName}",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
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
                    color = when (state.stageId) {
                        "initial", "letters" -> MaterialTheme.colorScheme.primaryContainer
                        "medial" -> MaterialTheme.colorScheme.secondaryContainer
                        "rhyme" -> MaterialTheme.colorScheme.tertiaryContainer
                        "tone" -> MaterialTheme.colorScheme.errorContainer
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    },
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "阶段: ${state.stageLabel}",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                // 和弦按下提示 / 解码信息（固定区域，始终占位）
                if (state.formingChord.isNotEmpty()) {
                    val chordLabel = state.formingChord.toList().sorted().joinToString("+")
                    // 按压时即显示松开后的解码结果，如「和弦: A+B->b」；
                    // 多指逐个松开时 formingChord/preview 保持不变（与最终提交一致）
                    val previewSuffix =
                        if (state.chordPreview.isNotEmpty()) "->${state.chordPreview}" else ""
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "和弦: $chordLabel$previewSuffix",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                } else if (state.decodedInfo.isNotEmpty()) {
                    Text(
                        text = "→ ${state.decodedInfo}",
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
                            isPressed = state.pressedKeys.contains(key),
                            onKeyDown = { ChordSession.onKey(key, true) },
                            onKeyUp = { ChordSession.onKey(key, false) },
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
                    onClick = { ChordSession.backspace() },
                    modifier = Modifier.weight(1f),
                    enabled = state.outputText.isNotEmpty() || state.currentSyllable.isNotEmpty()
                ) {
                    Text("⌫ 退格")
                }
                OutlinedButton(
                    onClick = { ChordSession.space() },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("␣ 空格")
                }
                OutlinedButton(
                    onClick = { ChordSession.clearAll() },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    enabled = state.outputText.isNotEmpty() || state.currentSyllable.isNotEmpty()
                ) {
                    Text("✕ 清空")
                }
            }

            // ── 批量模式: "完成并朗读" 按钮 ──
            if (!state.instantMode) {
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = { ChordSession.speakConverted() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp),
                    enabled = state.ttsInitialized && !state.isSpeaking && state.outputText.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text(
                        text = if (state.isSpeaking) "朗读中…" else "🔊 完成并朗读",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // ── 提示 ──
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (state.schemeId == "v2") {
                    "2~5键和弦拼字母 · 单按A–D选声调(1-4)结束 · 单按E${clearWord} · 输出如 zhong1 · 轻声用1声"
                } else {
                    "多指同时按下多个键组成和弦 · 声母→介音→韵基→声调 · 输出拼音+数字如 zhong1 · 5键全按=${clearWord}"
                },
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                textAlign = TextAlign.Center,
                lineHeight = 15.sp
            )
        }
    }

}

/**
 * 全屏设置页：输入方案 / 全局按键发声 / 朗读模式 / 清空键行为。
 * 由 [ChordInputScreen] 点击 ⚙ 时整页替换输入界面；返回键或 ← 按钮关闭。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val state by ChordSession.state.collectAsState()

    // ── 无障碍服务启用状态 + 电池优化白名单（从系统设置返回后刷新） ──
    var accessibilityEnabled by remember { mutableStateOf(isAccessibilityServiceEnabled(context)) }
    var ignoringBattery by remember { mutableStateOf(isIgnoringBatteryOptimizations(context)) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                accessibilityEnabled = isAccessibilityServiceEnabled(context)
                ignoringBattery = isIgnoringBatteryOptimizations(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // ── Android 13+ 通知权限（全局监听常驻通知需要） ──
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) ChordSession.setGlobalListening(true)
    }

    fun enableGlobalListening() {
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            ChordSession.setGlobalListening(true)
        }
    }

    val supportsGlobalListening = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O

    // 返回键关闭设置页
    BackHandler(onBack = onBack)

    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            // ── 顶栏：返回 + 标题 ──
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onBack) {
                    Text("← 返回", fontSize = 15.sp)
                }
                Text(
                    text = "⚙ 设置",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            }

                // ── 输入方案 ──
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                ) {
                    Text(
                        text = "⌨ 输入方案",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = state.schemeId == "v1",
                            onClick = { ChordSession.setScheme("v1") },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("拼音编码", fontSize = 13.sp, maxLines = 1)
                        }
                        SegmentedButton(
                            selected = state.schemeId == "v2",
                            onClick = { ChordSession.setScheme("v2") },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("字母直输", fontSize = 13.sp, maxLines = 1)
                        }
                    }
                }

                // ── 全局按键发声 ──
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (state.globalListening)
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                        else
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "♿ 全局按键发声",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = when {
                                    !supportsGlobalListening -> "系统不支持"
                                    !accessibilityEnabled -> "服务未开启"
                                    !state.serviceConnected -> "服务未连接"
                                    state.globalListening -> "监听中"
                                    else -> "监听已暂停"
                                },
                                fontSize = 12.sp,
                                color = if (state.globalListening)
                                    MaterialTheme.colorScheme.primary
                                else
                                    MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        if (!supportsGlobalListening) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "全局按键需要 Android 8.0 及以上系统，当前版本仅支持应用内输入。",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.error
                            )
                        } else if (!accessibilityEnabled) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "开启无障碍服务后，在任意应用（微信、短信、浏览器…）按 A–E 五键即可发声。",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Button(
                                onClick = {
                                    context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(40.dp)
                            ) {
                                Text("去系统设置开启无障碍服务", fontSize = 14.sp)
                            }
                        } else {
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "全局监听",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Switch(
                                    checked = state.globalListening,
                                    onCheckedChange = { on ->
                                        if (on) enableGlobalListening() else ChordSession.setGlobalListening(false)
                                    },
                                    modifier = Modifier.height(28.dp)
                                )
                            }
                            if (state.globalListening) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "任意界面按 A–E 五键发声 · 通知栏一键暂停 · 后台常驻保护中",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (!state.serviceConnected) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "服务未连接：应用可能被系统「强行停止」，重新打开本应用即可恢复。",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                            if (!ignoringBattery) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "⚠ 未允许后台运行，可能被系统清理",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                    TextButton(onClick = { requestIgnoreBatteryOptimizations(context) }) {
                                        Text("允许后台运行", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // ── 朗读模式（逐字/批量） ──
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "🔊 朗读模式",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = if (state.instantMode) "逐字：每输入一个音节立即朗读" else "批量：全部输入后统一朗读",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = state.instantMode,
                        onCheckedChange = { ChordSession.setInstantMode(it) },
                        modifier = Modifier.height(28.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // ── 清空键行为 ──
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 4.dp)
                ) {
                    Text(
                        text = "🚫 清空键行为",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    Text(
                        text = if (state.schemeId == "v2") "方案2：单按 E 键时执行" else "方案1：五键全按时执行",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 6.dp)
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = !state.clearActionBackspace,
                            onClick = { ChordSession.setClearActionBackspace(false) },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("清空", fontSize = 13.sp, maxLines = 1)
                        }
                        SegmentedButton(
                            selected = state.clearActionBackspace,
                            onClick = { ChordSession.setClearActionBackspace(true) },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("退格", fontSize = 13.sp, maxLines = 1)
                        }
                    }
                }
        }
    }
}
