package com.pine.inputspeak

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

/**
 * 全局监听状态通知：监听开启时常驻显示低优先级通知，可一键暂停。
 * 保证用户在其他应用中也能随时知道监听状态并关闭。
 */
object ListeningNotifier {

    const val CHANNEL_ID = "chord_global_listening"
    const val NOTIFICATION_ID = 1001

    /**
     * 根据全局监听开关同步前台服务与通知：
     * 开启 → 启动保活前台服务（前台服务自带常驻通知）；
     * 关闭 → 停止前台服务并移除通知。
     */
    fun update(context: Context) {
        val appContext = context.applicationContext
        val nm = appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (!ChordSession.isGlobalListening()) {
            // 停止保活前台服务（幂等）
            appContext.stopService(Intent(appContext, ChordForegroundService::class.java))
            nm.cancel(NOTIFICATION_ID)
            return
        }
        ensureChannel(nm)
        startKeepAliveService(appContext, nm)
    }

    /**
     * 常驻通知（由保活前台服务通过 startForeground 展示，或作为降级普通通知）。
     * Android 13+ 无通知权限时前台服务仍会启动保活，只是通知不显示。
     */
    fun buildNotification(context: Context): Notification {
        val appContext = context.applicationContext
        val pauseIntent = PendingIntent.getBroadcast(
            appContext,
            0,
            Intent(appContext, ListeningToggleReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val openIntent = PendingIntent.getActivity(
            appContext,
            0,
            Intent(appContext, ButtonListActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("五键输入监听中")
            .setContentText("任意界面按 A–E 五键即可发声 · 点击暂停")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setContentIntent(openIntent)
            .addAction(0, "暂停", pauseIntent)
            .build()
    }

    /** 以前台服务形式常驻，提升进程优先级，防止被内存回收/厂商清理器误杀 */
    private fun startKeepAliveService(context: Context, nm: NotificationManager) {
        val intent = Intent(context, ChordForegroundService::class.java)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        } catch (e: IllegalStateException) {
            // Android 12+ 后台启动受限（含 ForegroundServiceStartNotAllowedException）时
            // 降级为普通通知；此时无障碍服务绑定本身仍在保活，
            // 下次打开应用时 update() 会重新尝试拉起前台服务
            if (Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                return
            }
            nm.notify(NOTIFICATION_ID, buildNotification(context))
        }
    }

    private fun ensureChannel(nm: NotificationManager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "全局按键监听",
                NotificationManager.IMPORTANCE_LOW
            )
            channel.description = "开启全局按键发声时显示的常驻状态通知"
            nm.createNotificationChannel(channel)
        }
    }
}

/** 通知栏「暂停」动作接收器：关闭全局监听。 */
class ListeningToggleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        ChordSession.init(context)
        ChordSession.setGlobalListening(false)
    }
}
