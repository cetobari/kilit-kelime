package com.cagatay.kilitkelime

import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.view.View
import android.view.WindowManager

class LockService : Service() {

    companion object {
        const val CHANNEL = "kilit_kelime_card"
        const val NOTIF_ID = 42
        const val ACTION_REFRESH = "com.cagatay.kilitkelime.REFRESH"

        fun start(c: Context) {
            val i = Intent(c, LockService::class.java)
            if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i) else c.startService(i)
        }

        fun refresh(c: Context) {
            val i = Intent(c, LockService::class.java).setAction(ACTION_REFRESH)
            if (Build.VERSION.SDK_INT >= 26) c.startForegroundService(i) else c.startService(i)
        }

        fun stop(c: Context) {
            c.stopService(Intent(c, LockService::class.java))
        }
    }

    private var registered = false
    private var anchor: View? = null

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            when (i.action) {
                Intent.ACTION_SCREEN_ON -> onScreenOn()
                Intent.ACTION_SCREEN_OFF -> {
                    // Sonraki açılış için yeni kartı hazırla
                    Engine.advance(c)
                    postCard()
                }
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        if (Build.VERSION.SDK_INT >= 26) {
            val ch = NotificationChannel(CHANNEL, "Kilit ekranı kartı", NotificationManager.IMPORTANCE_LOW)
            ch.lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            ch.setShowBadge(false)
            getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val n = buildNotification()
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(NOTIF_ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIF_ID, n)
        }
        if (!registered) {
            val f = IntentFilter()
            f.addAction(Intent.ACTION_SCREEN_ON)
            f.addAction(Intent.ACTION_SCREEN_OFF)
            registerReceiver(receiver, f)
            registered = true
        }
        addAnchor()
        return START_STICKY
    }

    override fun onDestroy() {
        if (registered) {
            try {
                unregisterReceiver(receiver)
            } catch (_: Exception) {
            }
            registered = false
        }
        removeAnchor()
        super.onDestroy()
    }

    // 1 pikselik görünmez pencere: arka plandan etkinlik açmaya izin verilmesine yardım eder
    private fun addAnchor() {
        if (anchor != null) return
        if (!Settings.canDrawOverlays(this)) return
        try {
            val v = View(this)
            val lp = WindowManager.LayoutParams(
                1, 1,
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
                PixelFormat.TRANSLUCENT
            )
            getSystemService(WindowManager::class.java).addView(v, lp)
            anchor = v
        } catch (_: Exception) {
        }
    }

    private fun removeAnchor() {
        val v = anchor ?: return
        try {
            getSystemService(WindowManager::class.java).removeView(v)
        } catch (_: Exception) {
        }
        anchor = null
    }

    private fun onScreenOn() {
        if (!Engine.overlayOn(this)) return
        if (!Settings.canDrawOverlays(this)) return
        val km = getSystemService(KeyguardManager::class.java)
        if (!km.isKeyguardLocked) return
        try {
            val i = Intent(this, LockCardActivity::class.java)
            i.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or
                    Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_NO_ANIMATION or
                    Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
            )
            startActivity(i)
        } catch (_: Exception) {
        }
    }

    private fun postCard() {
        getSystemService(NotificationManager::class.java).notify(NOTIF_ID, buildNotification())
    }

    private fun buildNotification(): Notification {
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val b = if (Build.VERSION.SDK_INT >= 26) Notification.Builder(this, CHANNEL) else Notification.Builder(this)
        b.setSmallIcon(R.drawable.ic_stat)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setContentIntent(open)

        if (Engine.notifOn(this)) {
            val c = Engine.current(this)
            val head = if (c.isTip) c.title else c.title + "  •  " + c.sub
            val full = if (c.isTip) c.body else c.body + "\n" + c.body2
            b.setContentTitle(head)
                .setContentText(if (c.isTip) c.body else c.body)
                .setSubText(c.langLabel)
                .setStyle(Notification.BigTextStyle().bigText(full))
        } else {
            b.setContentTitle("Kilit Kelime çalışıyor")
        }
        return b.build()
    }
}
