package br.com.itzreal.islandbar

import android.Manifest
import android.app.NotificationManager
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.BaseAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.ImageView
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

data class AppEntry(
    val packageName: String,
    val label: String,
    val icon: Drawable
)

class MainActivity : AppCompatActivity() {

    private lateinit var tvStatus: TextView
    private lateinit var tvSelectedCount: TextView
    private lateinit var btnToggleService: Button
    private lateinit var btnBattery: Button
    private lateinit var listApps: ListView

    private val apps = mutableListOf<AppEntry>()
    private val selected = mutableListOf<String>()
    private lateinit var adapter: AppListAdapter

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvStatus = findViewById(R.id.tvStatus)
        tvSelectedCount = findViewById(R.id.tvSelectedCount)
        btnToggleService = findViewById(R.id.btnToggleService)
        btnBattery = findViewById(R.id.btnBattery)
        listApps = findViewById(R.id.listApps)

        requestNotifPermissionIfNeeded()

        loadInstalledApps()
        loadInitialSelection()

        adapter = AppListAdapter()
        listApps.adapter = adapter
        listApps.setOnItemClickListener { _, _, position, _ ->
            val entry = apps[position]
            if (selected.contains(entry.packageName)) {
                selected.remove(entry.packageName)
            } else {
                if (selected.size >= Prefs.MAX_APPS) {
                    Toast.makeText(
                        this,
                        "Limite de ${Prefs.MAX_APPS} apps fixados na barra.",
                        Toast.LENGTH_SHORT
                    ).show()
                    return@setOnItemClickListener
                }
                selected.add(entry.packageName)
            }
            Prefs.setPinnedPackages(this, selected)
            updateCountersAndUi()
            adapter.notifyDataSetChanged()
            if (Prefs.isEnabled(this)) {
                startOrRefreshService()
            }
        }

        btnToggleService.setOnClickListener {
            val next = !Prefs.isEnabled(this)
            Prefs.setEnabled(this, next)
            if (next) {
                startOrRefreshService()
            } else {
                val stopIntent = Intent(this, IslandBarService::class.java).apply {
                    action = IslandBarService.ACTION_STOP
                }
                startService(stopIntent)
            }
            updateCountersAndUi()
        }

        btnBattery.setOnClickListener {
            requestIgnoreBatteryOptimization()
        }

        updateCountersAndUi()
    }

    private val notifications by lazy {
        getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    }

    private fun canNotify() = notifications.areNotificationsEnabled() &&
        notifications.getNotificationChannel(IslandBarService.CHANNEL_ID)?.importance != NotificationManager.IMPORTANCE_NONE

    private fun isPublished() = notifications.activeNotifications.any {
        it.id == IslandBarService.NOTIFICATION_ID
    }

    override fun onResume() {
        super.onResume()
        updateCountersAndUi()
        if (Prefs.isEnabled(this) && canNotify() && !isPublished()) startOrRefreshService()
    }

    private fun requestNotifPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= 33) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    1001
                )
            }
        }
    }

    private fun loadInstalledApps() {
        apps.clear()
        val pm = packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val list = pm.queryIntentActivities(mainIntent, 0)
        val seen = mutableSetOf<String>()
        for (ri in list) {
            val pkg = ri.activityInfo.packageName
            if (pkg == packageName || !seen.add(pkg)) continue
            val label = ri.loadLabel(pm).toString()
            val icon = ri.loadIcon(pm)
            apps.add(AppEntry(pkg, label, icon))
        }
        apps.sortBy { it.label.lowercase() }
    }

    private fun loadInitialSelection() {
        selected.clear()
        if (Prefs.hasSavedSelection(this)) {
            val installedPkgs = apps.map { it.packageName }.toSet()
            selected.addAll(Prefs.getPinnedPackages(this).filter { it in installedPkgs })
        } else {
            // Primeira abertura: já fixa até 5 apps automaticamente
            val defaults = apps.take(5).map { it.packageName }
            selected.addAll(defaults)
            Prefs.setPinnedPackages(this, selected)
        }
    }

    private fun startOrRefreshService() {
        val intent = Intent(this, IslandBarService::class.java).apply {
            action = IslandBarService.ACTION_REFRESH
        }
        try {
            ContextCompat.startForegroundService(this, intent)
            tvStatus.postDelayed({ if (!isDestroyed) updateCountersAndUi() }, 1200L)
        } catch (e: Exception) {
            Toast.makeText(this, "Erro ao iniciar barra: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun updateCountersAndUi() {
        val enabled = Prefs.isEnabled(this)
        if (enabled) {
            val allowed = canNotify()
            val published = allowed && isPublished()
            tvStatus.text = when {
                !allowed -> "Notificações bloqueadas. Toque para abrir os ajustes."
                published -> "Barra ativa na cortina"
                else -> "Barra ausente. Toque para restaurar."
            }
            tvStatus.setTextColor(if (published) 0xFF10B981.toInt() else 0xFFF59E0B.toInt())
            tvStatus.setOnClickListener {
                if (!canNotify()) {
                    val settings = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                        .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
                    runCatching { startActivity(settings) }.onFailure {
                        Toast.makeText(this, "Confira as notificações nas configurações do Android.", Toast.LENGTH_LONG).show()
                    }
                } else if (!isPublished()) startOrRefreshService()
            }
            tvStatus.isClickable = !published
            btnToggleService.text = "Pausar barra"
            btnToggleService.setBackgroundColor(0xFFDC2626.toInt())
        } else {
            tvStatus.setOnClickListener(null)
            tvStatus.isClickable = false
            tvStatus.text = "Barra pausada"
            tvStatus.setTextColor(0xFFF59E0B.toInt())
            btnToggleService.text = "Ativar barra"
            btnToggleService.setBackgroundColor(0xFF10B981.toInt())
        }
        tvSelectedCount.text = "Apps fixados na cortina (${selected.size}/${Prefs.MAX_APPS})"
        updateBatteryButton()
    }

    private fun updateBatteryButton() {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        val ignoring = pm.isIgnoringBatteryOptimizations(packageName)
        if (ignoring) {
            btnBattery.text = "Bateria liberada ✓"
            btnBattery.setBackgroundColor(0xFF065F46.toInt())
        } else {
            btnBattery.text = "Liberar bateria"
            btnBattery.setBackgroundColor(0xFF334155.toInt())
        }
    }

    @SuppressLint("BatteryLife")
    private fun requestIgnoreBatteryOptimization() {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        if (pm.isIgnoringBatteryOptimizations(packageName)) {
            Toast.makeText(this, "Bateria já está sem restrições!", Toast.LENGTH_SHORT).show()
            return
        }
        try {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(intent)
        } catch (_: Exception) {
            try {
                startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            } catch (_: Exception) {
            }
        }
    }

    private inner class AppListAdapter : BaseAdapter() {
        override fun getCount(): Int = apps.size
        override fun getItem(position: Int): Any = apps[position]
        override fun getItemId(position: Int): Long = position.toLong()

        override fun getView(position: Int, convertView: View?, parent: ViewGroup?): View {
            val view = convertView ?: LayoutInflater.from(this@MainActivity)
                .inflate(R.layout.item_app, parent, false)
            val entry = apps[position]
            view.findViewById<ImageView>(R.id.ivIcon).setImageDrawable(entry.icon)
            view.findViewById<TextView>(R.id.tvName).text = entry.label
            view.findViewById<TextView>(R.id.tvPackage).text = entry.packageName
            view.findViewById<CheckBox>(R.id.cbSelected).isChecked =
                selected.contains(entry.packageName)
            return view
        }
    }
}
