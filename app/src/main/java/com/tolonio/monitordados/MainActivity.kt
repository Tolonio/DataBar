package com.tolonio.monitordados

import android.Manifest
import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.telephony.TelephonyManager
import android.view.LayoutInflater
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.RadioButton
import android.widget.TextView
import android.widget.Toast
import com.tolonio.monitordados.DataUsage.fmt
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.roundToInt

class MainActivity : Activity() {
    private lateinit var txtSub: TextView
    private lateinit var txtCycle: TextView
    private lateinit var txtPlan: TextView
    private lateinit var txtToday: TextView
    private lateinit var lblLeft: TextView
    private lateinit var txtLeft: TextView
    private lateinit var txtRenew: TextView
    private lateinit var txtForecast: TextView
    private lateinit var ring: RingView
    private lateinit var bars: BarsView
    private lateinit var accessBox: View
    private lateinit var settingsBox: View
    private lateinit var editPlan: EditText
    private lateinit var editDay: EditText
    private lateinit var radioCycle: RadioButton
    private lateinit var radioToday: RadioButton
    private lateinit var appsList: LinearLayout

    private class AppRow(val usage: AppUsage, val icon: Drawable?)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        Notifs.createChannels(this)

        txtSub = findViewById(R.id.txt_sub)
        txtCycle = findViewById(R.id.txt_cycle)
        txtPlan = findViewById(R.id.txt_plan)
        txtToday = findViewById(R.id.txt_today)
        lblLeft = findViewById(R.id.lbl_left)
        txtLeft = findViewById(R.id.txt_left)
        txtRenew = findViewById(R.id.txt_renew)
        txtForecast = findViewById(R.id.txt_forecast)
        ring = findViewById(R.id.ring)
        bars = findViewById(R.id.bars)
        accessBox = findViewById(R.id.access_box)
        settingsBox = findViewById(R.id.settings_box)
        editPlan = findViewById(R.id.edit_plan)
        editDay = findViewById(R.id.edit_day)
        radioCycle = findViewById(R.id.radio_cycle)
        radioToday = findViewById(R.id.radio_today)
        appsList = findViewById(R.id.apps_list)

        val p = Prefs(this)
        if (p.planGb > 0) editPlan.setText(p.planGb.toString().removeSuffix(".0"))
        editDay.setText(p.renewDay.toString())
        if (p.iconShowsToday) radioToday.isChecked = true else radioCycle.isChecked = true
        if (p.planGb <= 0f) settingsBox.visibility = View.VISIBLE

        findViewById<View>(R.id.btn_settings).setOnClickListener {
            settingsBox.visibility = if (settingsBox.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        }
        findViewById<Button>(R.id.btn_access).setOnClickListener {
            startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
        }
        findViewById<Button>(R.id.btn_save).setOnClickListener { save() }
        findViewById<Button>(R.id.btn_autostart).setOnClickListener { openAutostart() }
        findViewById<Button>(R.id.btn_battery).setOnClickListener { openBattery() }

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun save() {
        val p = Prefs(this)
        p.planGb = editPlan.text.toString().replace(',', '.').toFloatOrNull()?.coerceAtLeast(0f) ?: 0f
        p.renewDay = editDay.text.toString().toIntOrNull()?.coerceIn(1, 31) ?: 1
        p.iconShowsToday = radioToday.isChecked
        editDay.setText(p.renewDay.toString())
        settingsBox.visibility = View.GONE
        Toast.makeText(this, "Salvo", Toast.LENGTH_SHORT).show()
        refresh()
    }

    private fun refresh() {
        val access = DataUsage.hasAccess(this)
        accessBox.visibility = if (access) View.GONE else View.VISIBLE
        if (!access) return
        MonitorService.start(this)
        Thread {
            val s = DataUsage.snapshot(this) ?: return@Thread
            val days = DataUsage.lastDays(this, 7)
            val pm = packageManager
            val apps = DataUsage.perApp(this, s.cycleStart, System.currentTimeMillis())
                .take(15)
                .map { u ->
                    val icon = u.pkg?.let { pkg ->
                        try {
                            pm.getApplicationIcon(pkg)
                        } catch (e: Exception) {
                            null
                        }
                    }
                    AppRow(u, icon)
                }
            runOnUiThread { render(s, days, apps) }
        }.start()
    }

    private fun render(s: Snapshot, days: List<Pair<Long, Long>>, apps: List<AppRow>) {
        val p = Prefs(this)
        val operator = try {
            getSystemService(TelephonyManager::class.java).networkOperatorName.orEmpty()
        } catch (e: Exception) {
            ""
        }
        txtSub.text = listOf(operator, "renova todo dia ${p.renewDay}").filter { it.isNotBlank() }.joinToString(" • ")

        txtCycle.text = fmt(s.cycle)
        txtToday.text = fmt(s.today)
        txtRenew.text = if (s.daysLeft == 1) "1 dia" else "${s.daysLeft} dias"

        val totalDays = ((s.cycleEnd - s.cycleStart).toDouble() / Snapshot.DAY).roundToInt().coerceAtLeast(1)
        val elapsedDays = ceil((System.currentTimeMillis() - s.cycleStart).toDouble() / Snapshot.DAY)
            .toInt().coerceIn(1, totalDays)
        val perDay = s.cycle / elapsedDays
        val forecast = perDay * totalDays

        if (s.planBytes > 0) {
            txtPlan.text = "de ${fmt(s.planBytes)} • ${s.percent}%"
            ring.setProgress(s.cycle.toFloat() / s.planBytes)
            val left = s.planBytes - s.cycle
            lblLeft.text = if (left >= 0) "Restam" else "Passou"
            txtLeft.text = fmt(kotlin.math.abs(left))
            txtForecast.text = if (forecast > s.planBytes) {
                "No ritmo atual (${fmt(perDay)}/dia) o plano acaba antes de renovar."
            } else {
                "No ritmo atual (${fmt(perDay)}/dia) você fecha o ciclo com ~${fmt(forecast)}."
            }
        } else {
            txtPlan.text = "toque na engrenagem e informe o plano"
            ring.setProgress(0f)
            lblLeft.text = "Média/dia"
            txtLeft.text = fmt(perDay)
            txtForecast.text = "No ritmo atual você fecha o ciclo com ~${fmt(forecast)}."
        }

        val dayFmt = SimpleDateFormat("EEE", Locale.forLanguageTag("pt-BR"))
        val labels = days.mapIndexed { i, d ->
            if (i == days.lastIndex) "hoje" else dayFmt.format(d.first).removeSuffix(".").take(3)
        }
        bars.setData(days.map { it.second }, labels)

        appsList.removeAllViews()
        if (apps.isEmpty()) {
            appsList.addView(TextView(this).apply {
                text = "Nenhum consumo registrado no ciclo."
                setTextColor(getColor(R.color.text_dim))
            })
            return
        }
        val max = apps.first().usage.bytes.coerceAtLeast(1L)
        val inflater = LayoutInflater.from(this)
        for (row in apps) {
            val v = inflater.inflate(R.layout.item_app, appsList, false)
            val icon = v.findViewById<ImageView>(R.id.app_icon)
            if (row.icon != null) {
                icon.setImageDrawable(row.icon)
                icon.background = null
            } else {
                icon.setImageResource(R.drawable.ic_data)
                val pad = (10 * resources.displayMetrics.density).toInt()
                icon.setPadding(pad, pad, pad, pad)
            }
            v.findViewById<TextView>(R.id.app_name).text = row.usage.name
            v.findViewById<TextView>(R.id.app_bytes).text = fmt(row.usage.bytes)
            v.findViewById<ProgressBar>(R.id.app_bar).progress =
                ((row.usage.bytes * 1000) / max).toInt().coerceAtLeast(8)
            appsList.addView(v)
        }
    }

    /** Tela de "Início automático" do Xiaomi; em outros celulares abre os detalhes do app. */
    private fun openAutostart() {
        val xiaomi = Intent().setComponent(
            ComponentName(
                "com.miui.securitycenter",
                "com.miui.permcenter.autostart.AutoStartManagementActivity"
            )
        )
        try {
            startActivity(xiaomi)
        } catch (e: Exception) {
            openAppDetails()
        }
    }

    private fun openBattery() {
        try {
            startActivity(
                Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$packageName"))
            )
        } catch (e: Exception) {
            openAppDetails()
        }
    }

    private fun openAppDetails() {
        startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
        )
    }
}
