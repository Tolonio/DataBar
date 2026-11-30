package com.tolonio.monitordados

import android.content.Context

class Prefs(ctx: Context) {
    private val sp = ctx.getSharedPreferences("prefs", Context.MODE_PRIVATE)

    /** Tamanho do plano em GB; 0 = sem plano definido. */
    var planGb: Float
        get() = sp.getFloat("plan_gb", 0f)
        set(v) = sp.edit().putFloat("plan_gb", v).apply()

    /** Dia do mês em que o plano renova (1–31). */
    var renewDay: Int
        get() = sp.getInt("renew_day", 1)
        set(v) = sp.edit().putInt("renew_day", v).apply()

    /** true = ícone da barra mostra o consumo de hoje; false = do ciclo. */
    var iconShowsToday: Boolean
        get() = sp.getBoolean("icon_today", false)
        set(v) = sp.edit().putBoolean("icon_today", v).apply()

    fun alerted(level: Int, cycleStart: Long) = sp.getLong("alert_$level", 0L) == cycleStart

    fun markAlerted(level: Int, cycleStart: Long) =
        sp.edit().putLong("alert_$level", cycleStart).apply()
}
