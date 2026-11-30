package com.tolonio.monitordados

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.Icon
import com.tolonio.monitordados.DataUsage.fmt

object Notifs {
    const val CH_STATUS = "status"
    const val CH_ALERT = "alerta"
    const val ID_STATUS = 1
    private const val ID_ALERT = 2

    fun createChannels(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(
            NotificationChannel(CH_STATUS, "Consumo na barra", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Mostra o consumo de dados móveis na barra superior"
                setShowBadge(false)
            }
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_ALERT, "Alertas do plano", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Avisa quando o plano chega a 80% e 100%"
            }
        )
    }

    fun openApp(ctx: Context): PendingIntent = PendingIntent.getActivity(
        ctx, 0,
        Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )

    fun status(ctx: Context, s: Snapshot?): Notification {
        val b = Notification.Builder(ctx, CH_STATUS)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setCategory(Notification.CATEGORY_STATUS)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .setContentIntent(openApp(ctx))

        if (s == null) {
            return b.setSmallIcon(R.drawable.ic_data)
                .setContentTitle("Toque para liberar o acesso ao uso")
                .setContentText("Sem esse acesso o app não consegue ler o consumo")
                .build()
        }

        val iconBytes = if (Prefs(ctx).iconShowsToday) s.today else s.cycle
        b.setSmallIcon(Icon.createWithBitmap(textIcon(DataUsage.compact(iconBytes))))

        val title = if (s.planBytes > 0) {
            "Ciclo: ${fmt(s.cycle)} de ${fmt(s.planBytes)} (${s.percent}%)"
        } else {
            "Ciclo: ${fmt(s.cycle)}"
        }
        b.setContentTitle(title)
            .setContentText("Hoje: ${fmt(s.today)} • renova em ${s.daysLeft} dia(s)")
        if (s.planBytes > 0) b.setProgress(100, s.percent.coerceAtMost(100), false)
        return b.build()
    }

    /** Desenha o texto como ícone branco transparente para a barra de status. */
    fun textIcon(text: String): Bitmap {
        val size = 96
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            textSize = 84f
        }
        while (paint.measureText(text) > size - 2 && paint.textSize > 20f) paint.textSize -= 2f
        val y = size / 2f - (paint.descent() + paint.ascent()) / 2f
        Canvas(bmp).drawText(text, size / 2f, y, paint)
        return bmp
    }

    /** Avisa uma vez por ciclo ao passar de 80% e de 100% do plano. */
    fun checkAlerts(ctx: Context, s: Snapshot) {
        if (s.planBytes <= 0) return
        val p = Prefs(ctx)
        val level = when {
            s.percent >= 100 -> 100
            s.percent >= 80 -> 80
            else -> return
        }
        if (p.alerted(level, s.cycleStart)) return
        p.markAlerted(level, s.cycleStart)
        if (level == 100) p.markAlerted(80, s.cycleStart)

        val text = if (level == 100) {
            "Você usou todo o plano (${fmt(s.cycle)} de ${fmt(s.planBytes)})."
        } else {
            "Você já usou ${s.percent}% do plano. Faltam ${s.daysLeft} dia(s) para renovar."
        }
        val n = Notification.Builder(ctx, CH_ALERT)
            .setSmallIcon(R.drawable.ic_data)
            .setContentTitle("Dados móveis: $level% do plano")
            .setContentText(text)
            .setAutoCancel(true)
            .setContentIntent(openApp(ctx))
            .build()
        ctx.getSystemService(NotificationManager::class.java).notify(ID_ALERT, n)
    }
}
