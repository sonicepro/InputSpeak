package com.pine.inputspeak

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder

/**
 * 保活前台服务。
 *
 * 「全局监听」开启期间运行，把常驻通知升级为前台服务通知，
 * 使进程处于前台服务优先级，避免被系统内存回收与厂商清理器误杀。
 * 由 [ListeningNotifier] 启动/停止，通知内容与暂停动作与其共用。
 *
 * 注意：Android 的「强行停止」是设计上无法被任何应用规避的——
 * 被强停后前台服务与无障碍服务都不会自启，需用户重新打开应用。
 */
class ChordForegroundService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification = ListeningNotifier.buildNotification(this)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // Android 14（API 34）+ 必须声明前台服务类型；specialUse 已在 Manifest 声明
            startForeground(
                ListeningNotifier.NOTIFICATION_ID,
                notification,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                else
                    0
            )
        } else {
            startForeground(ListeningNotifier.NOTIFICATION_ID, notification)
        }
        // 被系统回收后尝试重建（强停除外，系统不会重启强停应用）
        return START_STICKY
    }
}
