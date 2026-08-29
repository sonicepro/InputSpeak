package com.pine.inputspeak

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.os.Build
import android.provider.Settings
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent

/**
 * 全局按键无障碍服务。
 *
 * 用户在系统设置中开启本服务、并在应用内打开「全局监听」开关后，
 * 在任意应用中按下物理键盘 A–E，本服务会在系统层先于前台应用
 * 收到按键事件，送入 [ChordSession] 完成和弦输入与 TTS 发声。
 * 总开关关闭时按键原样放行，不影响其他应用正常使用键盘。
 *
 * 注意：仅能拦截硬件按键（物理键盘），无法拦截软键盘。
 * 按键过滤需要 Android 8.0（API 26）+。
 */
class ChordAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        ChordSession.init(this)
        ChordSession.setServiceConnected(true)
        // API 26+：请求过滤按键事件（XML 中已声明，此处兜底兼容旧版本实现）
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val info = serviceInfo
            info.flags = info.flags or AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS
            serviceInfo = info
        }
        // 按总开关状态恢复 / 移除常驻通知
        ListeningNotifier.update(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // 本服务只做按键拦截，不关心无障碍事件
    }

    override fun onInterrupt() {
        // 无需处理
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        // 系统在 API 26+ 才会回调按键过滤事件
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return false
        // 总开关关闭 — 放行，不影响其他应用
        if (!ChordSession.isGlobalListening()) return false
        val key = mapChordKey(event.keyCode) ?: return false
        // A–E 按下/抬起送入会话（重复事件由会话内部的去重逻辑忽略）
        ChordSession.onKey(key, event.action == KeyEvent.ACTION_DOWN)
        // 消费事件：监听开启期间 A–E 键不再传递给前台应用
        return true
    }

    override fun onDestroy() {
        ChordSession.setServiceConnected(false)
        super.onDestroy()
    }
}

/** 判断本应用的无障碍服务是否已在系统设置中开启。 */
fun isAccessibilityServiceEnabled(context: Context): Boolean {
    val expected = ComponentName(context, ChordAccessibilityService::class.java).flattenToString()
    val enabledServices = Settings.Secure.getString(
        context.contentResolver,
        Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
    ) ?: return false
    return enabledServices.split(':').any { it.equals(expected, ignoreCase = true) }
}
