package com.tolonio.monitordados

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Religa o monitor depois de reiniciar o celular ou atualizar o app. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        MonitorService.start(context)
    }
}
