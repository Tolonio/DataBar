package com.tolonio.monitordados

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.tolonio.monitordados.DataUsage.fmt

/** Bloco do centro de controle: atualiza toda vez que a cortina é aberta. */
class UsageTileService : TileService() {
    private val main = Handler(Looper.getMainLooper())

    override fun onStartListening() {
        super.onStartListening()
        Thread {
            val s = DataUsage.snapshot(this)
            main.post {
                val t = qsTile ?: return@post
                if (s == null) {
                    t.label = "Dados"
                    t.subtitle = "Liberar acesso"
                    t.state = Tile.STATE_INACTIVE
                } else {
                    t.label = "${fmt(s.today)} hoje"
                    t.subtitle = if (s.planBytes > 0) {
                        "${s.percent}% do plano"
                    } else {
                        "${fmt(s.cycle)} no ciclo"
                    }
                    t.state = Tile.STATE_ACTIVE
                }
                t.updateTile()
            }
        }.start()
    }

    override fun onClick() {
        val i = Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= 34) {
            startActivityAndCollapse(
                PendingIntent.getActivity(this, 1, i, PendingIntent.FLAG_IMMUTABLE)
            )
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(i)
        }
    }
}
