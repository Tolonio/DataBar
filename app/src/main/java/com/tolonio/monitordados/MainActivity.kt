package com.tolonio.monitordados

import android.Manifest
import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.RadioButton
import android.widget.TextView
import android.widget.Toast
import com.tolonio.monitordados.DataUsage.fmt

class MainActivity : Activity() {
    private lateinit var txtToday: TextView
    private lateinit var txtCycle: TextView
    private lateinit var txtRenew: TextView
    private lateinit var bar: ProgressBar
    private lateinit var accessBox: View
    private lateinit var editPlan: EditText
    private lateinit var editDay: EditText
    private lateinit var radioCycle: RadioButton
    private lateinit var radioToday: RadioButton
    private lateinit var appsList: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        Notifs.createChannels(this)

        txtToday = findViewById(R.id.txt_today)
        txtCycle = findViewById(R.id.txt_cycle)
        txtRenew = findViewById(R.id.txt_renew)
        bar = findViewById(R.id.bar)
        accessBox = findViewById(R.id.access_box)
        editPlan = findViewById(R.id.edit_plan)
        editDay = findViewById(R.id.edit_day)
        radioCycle = findViewById(R.id.radio_cycle)
        radioToday = findViewById(R.id.radio_today)
        appsList = findViewById(R.id.apps_list)

        val p = Prefs(this)
        if (p.planGb > 0) editPlan.setText(p.planGb.toString().removeSuffix(".0"))
        editDay.setText(p.renewDay.toString())
        if (p.iconShowsToday) radioToday.isChecked = true else radioCycle.isChecked = true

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
        Toast.makeText(this, "Salvo", Toast.LENGTH_SHORT).show()
        refresh()
    }

    private fun refresh() {
        val access = DataUsage.hasAccess(this)
        accessBox.visibility = if (access) View.GONE else View.VISIBLE
        if (!access) {
            txtToday.text = "—"
            txtCycle.text = "Libere o acesso ao uso para começar"
            txtRenew.text = ""
            bar.visibility = View.GONE
            return
        }
        MonitorService.start(this)
        Thread {
            val s = DataUsage.snapshot(this)
            val apps = s?.let { DataUsage.perApp(this, it.cycleStart, System.currentTimeMillis()) }
                ?: emptyList()
            runOnUiThread { render(s, apps) }
        }.start()
    }

    private fun render(s: Snapshot?, apps: List<AppUsage>) {
        if (s == null) return
        txtToday.text = fmt(s.today)
        txtCycle.text = if (s.planBytes > 0) {
            "${fmt(s.cycle)} de ${fmt(s.planBytes)} (${s.percent}%)"
        } else {
            fmt(s.cycle)
        }
        txtRenew.text = "Renova em ${s.daysLeft} dia(s) — todo dia ${Prefs(this).renewDay}"
        if (s.planBytes > 0) {
            bar.visibility = View.VISIBLE
            bar.progress = s.percent.coerceAtMost(100)
        } else {
            bar.visibility = View.GONE
        }

        appsList.removeAllViews()
        if (apps.isEmpty()) {
            appsList.addView(TextView(this).apply { text = "Nenhum consumo registrado no ciclo." })
            return
        }
        val pad = (6 * resources.displayMetrics.density).toInt()
        for (app in apps.take(20)) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, pad, 0, pad)
            }
            row.addView(TextView(this).apply {
                text = app.name
                textSize = 16f
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            row.addView(TextView(this).apply {
                text = fmt(app.bytes)
                textSize = 16f
            })
            appsList.addView(row)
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
