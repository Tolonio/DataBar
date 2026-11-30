package com.tolonio.monitordados

import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.service.quicksettings.TileService

/**
 * Serviço em primeiro plano que mantém a notificação fixa (o número na barra superior)
 * e atualiza o widget e o bloco do centro de controle a cada minuto.
 */
class MonitorService : Service() {
    private lateinit var thread: HandlerThread
    private lateinit var handler: Handler

    private val tick = object : Runnable {
        override fun run() {
            refresh()
            handler.postDelayed(this, INTERVAL_MS)
        }
    }

    private val screenOn = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) = refreshNow()
    }

    override fun onCreate() {
        super.onCreate()
        Notifs.createChannels(this)
        val n = Notifs.status(this, DataUsage.snapshot(this))
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(Notifs.ID_STATUS, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(Notifs.ID_STATUS, n)
        }
        thread = HandlerThread("monitor").also { it.start() }
        handler = Handler(thread.looper)
        registerReceiver(screenOn, IntentFilter(Intent.ACTION_SCREEN_ON))
        handler.post(tick)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        refreshNow()
        return START_STICKY
    }

    private fun refreshNow() {
        handler.removeCallbacks(tick)
        handler.post(tick)
    }

    private fun refresh() {
        val s = DataUsage.snapshot(this)
        getSystemService(NotificationManager::class.java)
            .notify(Notifs.ID_STATUS, Notifs.status(this, s))
        UsageWidget.updateAll(this, s)
        if (s != null) Notifs.checkAlerts(this, s)
        try {
            TileService.requestListeningState(this, ComponentName(this, UsageTileService::class.java))
        } catch (e: Exception) {
            // bloco não adicionado ao centro de controle
        }
    }

    override fun onDestroy() {
        try {
            unregisterReceiver(screenOn)
        } catch (e: Exception) {
        }
        handler.removeCallbacksAndMessages(null)
        thread.quitSafely()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val INTERVAL_MS = 60_000L

        fun start(ctx: Context) {
            if (!DataUsage.hasAccess(ctx)) return
            try {
                ctx.startForegroundService(Intent(ctx, MonitorService::class.java))
            } catch (e: Exception) {
                // O sistema pode bloquear o início em segundo plano; tenta de novo ao abrir o app.
            }
        }
    }
}
