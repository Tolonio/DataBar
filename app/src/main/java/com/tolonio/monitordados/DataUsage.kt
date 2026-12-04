package com.tolonio.monitordados

import android.Manifest
import android.app.AppOpsManager
import android.app.usage.NetworkStats
import android.app.usage.NetworkStatsManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.os.Process
import java.util.Calendar
import java.util.Locale

/** Consumo de dados móveis num instante. Valores em bytes, datas em epoch ms. */
data class Snapshot(
    val today: Long,
    val cycle: Long,
    val cycleStart: Long,
    val cycleEnd: Long,
    val planBytes: Long,
) {
    val percent: Int get() = if (planBytes > 0) ((cycle * 100) / planBytes).toInt() else 0
    val daysLeft: Int
        get() = ((cycleEnd - System.currentTimeMillis() + DAY - 1) / DAY).toInt().coerceAtLeast(0)

    companion object {
        const val DAY = 24L * 60 * 60 * 1000
    }
}

data class AppUsage(val name: String, val bytes: Long, val pkg: String? = null)

object DataUsage {
    private const val GB = 1024.0 * 1024 * 1024
    private const val MB = 1024.0 * 1024
    private val PT: Locale = Locale.forLanguageTag("pt-BR")

    fun hasAccess(ctx: Context): Boolean {
        val ops = ctx.getSystemService(AppOpsManager::class.java)
        val mode = ops.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), ctx.packageName
        )
        return if (mode == AppOpsManager.MODE_DEFAULT) {
            ctx.checkCallingOrSelfPermission(Manifest.permission.PACKAGE_USAGE_STATS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            mode == AppOpsManager.MODE_ALLOWED
        }
    }

    fun startOfToday(): Long = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private fun Calendar.setClampedDay(day: Int) {
        set(Calendar.DAY_OF_MONTH, minOf(day, getActualMaximum(Calendar.DAY_OF_MONTH)))
    }

    /** Início e fim do ciclo do plano que contém [nowMs], renovando no dia [renewDay]. */
    fun cycleBounds(renewDay: Int, nowMs: Long = System.currentTimeMillis()): Pair<Long, Long> {
        val start = Calendar.getInstance().apply {
            timeInMillis = nowMs
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            set(Calendar.DAY_OF_MONTH, 1)
            setClampedDay(renewDay)
        }
        if (start.timeInMillis > nowMs) {
            start.set(Calendar.DAY_OF_MONTH, 1)
            start.add(Calendar.MONTH, -1)
            start.setClampedDay(renewDay)
        }
        val end = (start.clone() as Calendar).apply {
            set(Calendar.DAY_OF_MONTH, 1)
            add(Calendar.MONTH, 1)
            setClampedDay(renewDay)
        }
        return start.timeInMillis to end.timeInMillis
    }

    private fun nsm(ctx: Context) = ctx.getSystemService(NetworkStatsManager::class.java)

    /** Total de dados móveis do aparelho (inclui hotspot e apps excluídos). */
    @Suppress("DEPRECATION")
    fun mobileBytes(ctx: Context, start: Long, end: Long): Long = try {
        val b = nsm(ctx).querySummaryForDevice(ConnectivityManager.TYPE_MOBILE, null, start, end)
        b.rxBytes + b.txBytes
    } catch (e: Exception) {
        0L
    }

    /** null quando o acesso ao uso ainda não foi liberado. */
    fun snapshot(ctx: Context): Snapshot? {
        if (!hasAccess(ctx)) return null
        val p = Prefs(ctx)
        val now = System.currentTimeMillis()
        val (cs, ce) = cycleBounds(p.renewDay, now)
        return Snapshot(
            today = mobileBytes(ctx, startOfToday(), now),
            cycle = mobileBytes(ctx, cs, now),
            cycleStart = cs,
            cycleEnd = ce,
            planBytes = (p.planGb * GB).toLong(),
        )
    }

    /** Consumo por app no período, do maior para o menor. */
    @Suppress("DEPRECATION")
    fun perApp(ctx: Context, start: Long, end: Long): List<AppUsage> {
        val totals = HashMap<Int, Long>()
        try {
            val stats = nsm(ctx).querySummary(ConnectivityManager.TYPE_MOBILE, null, start, end)
            val bucket = NetworkStats.Bucket()
            while (stats.hasNextBucket()) {
                stats.getNextBucket(bucket)
                totals[bucket.uid] = (totals[bucket.uid] ?: 0L) + bucket.rxBytes + bucket.txBytes
            }
            stats.close()
        } catch (e: Exception) {
            return emptyList()
        }
        val pm = ctx.packageManager
        val named = LinkedHashMap<String, Long>()
        val pkgOf = HashMap<String, String?>()
        for ((uid, bytes) in totals) {
            val name = appName(pm, uid)
            named[name] = (named[name] ?: 0L) + bytes
            if (!pkgOf.containsKey(name)) {
                pkgOf[name] = if (uid >= Process.FIRST_APPLICATION_UID) pm.getPackagesForUid(uid)?.firstOrNull() else null
            }
        }
        return named.filter { it.value > 0 }
            .map { AppUsage(it.key, it.value, pkgOf[it.key]) }
            .sortedByDescending { it.bytes }
    }

    /** Consumo de cada um dos últimos [days] dias (o último é hoje). */
    fun lastDays(ctx: Context, days: Int): List<Pair<Long, Long>> {
        val today = startOfToday()
        val now = System.currentTimeMillis()
        return (days - 1 downTo 0).map { back ->
            val c = Calendar.getInstance().apply { timeInMillis = today; add(Calendar.DAY_OF_MONTH, -back) }
            val start = c.timeInMillis
            c.add(Calendar.DAY_OF_MONTH, 1)
            start to mobileBytes(ctx, start, minOf(c.timeInMillis, now))
        }
    }

    private fun appName(pm: PackageManager, uid: Int): String = when {
        uid == NetworkStats.Bucket.UID_REMOVED -> "Apps excluídos"
        uid == NetworkStats.Bucket.UID_TETHERING -> "Hotspot (roteador)"
        uid < Process.FIRST_APPLICATION_UID -> "Apps do sistema"
        else -> {
            val pkgs = pm.getPackagesForUid(uid)
            if (pkgs.isNullOrEmpty()) {
                "Apps do sistema"
            } else {
                try {
                    pm.getApplicationLabel(pm.getApplicationInfo(pkgs[0], 0)).toString()
                } catch (e: Exception) {
                    pkgs[0]
                }
            }
        }
    }

    fun fmt(b: Long): String =
        if (b >= GB) String.format(PT, "%.2f GB", b / GB) else String.format(PT, "%.1f MB", b / MB)

    /** Texto curto para o ícone da barra: "35G", "1,2G", "850M". */
    fun compact(b: Long): String = when {
        b >= 10 * GB -> String.format(PT, "%.0fG", b / GB)
        b >= GB -> String.format(PT, "%.1fG", b / GB)
        b >= 10 * MB -> String.format(PT, "%.0fM", b / MB)
        else -> String.format(PT, "%.1fM", b / MB)
    }
}
