package br.com.itzreal.islandbar.acesso

import android.app.Activity
import android.content.Intent
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.*
import android.provider.Settings
import android.text.Editable
import android.text.TextWatcher
import android.view.*
import android.widget.*
import java.util.concurrent.Executors

private typealias Row = Entry<LauncherActivityInfo, UserHandle>

class AccessActivity : Activity() {
    private val launcher by lazy { getSystemService(LAUNCHER_APPS_SERVICE) as LauncherApps }
    private val users by lazy { getSystemService(USER_SERVICE) as UserManager }
    private val self = android.os.Process.myUserHandle()
    private val executor = Executors.newSingleThreadExecutor()
    private val ink = Color.rgb(16, 34, 48)
    private val green = Color.rgb(0, 98, 79)
    private lateinit var message: TextView
    private lateinit var search: EditText
    private lateinit var list: ListView
    private var all = emptyList<Row>()
    private var shown = emptyList<Row>()
    private var state = ""
    private var generation = 0

    private fun dp(value: Int) = (resources.displayMetrics.density * value).toInt()
    private fun label(title: String, size: Float) = TextView(this).apply {
        text = title
        textSize = size
        setTextColor(ink)
        setPadding(0, dp(6), 0, dp(6))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = ink
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        val body = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(12), dp(18), 0)
            setBackgroundColor(Color.WHITE)
        }
        body.addView(label("Island Acesso", 25f).apply { setTypeface(null, Typeface.BOLD) })
        val actions = LinearLayout(this)
        fun addButton(title: String, action: () -> Unit) {
            actions.addView(Button(this).apply {
                text = title
                isAllCaps = false
                setTextColor(green)
                setOnClickListener { action() }
            }, LinearLayout.LayoutParams(0, -2, 1f))
        }
        addButton("Abrir Island") {
            val intent = packageManager.getLaunchIntentForPackage(ISLAND)
                ?: Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$ISLAND"))
            safely { startActivity(intent) }
        }
        addButton("Atualizar") { refresh() }
        body.addView(actions)
        message = label("", 15f)
        message.accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
        body.addView(message)
        search = EditText(this).apply {
            hint = "Buscar nos apps de trabalho"
            setSingleLine()
            setTextColor(ink)
            setHintTextColor(Color.DKGRAY)
            addTextChangedListener(object : TextWatcher {
                override fun afterTextChanged(s: Editable?) = filter()
                override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
                override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            })
        }
        body.addView(search)
        list = ListView(this).apply {
            adapter = rows
            setOnItemClickListener { _, _, index, _ ->
                val row = shown.getOrNull(index) ?: return@setOnItemClickListener
                if (row.profile != self && row.target.user == row.profile) safely {
                    launcher.startMainActivity(row.target.componentName, row.profile, null, null)
                }
            }
        }
        body.addView(list, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(body)
    }

    private fun safely(block: () -> Unit) {
        try { block() } catch (_: RuntimeException) {
            Toast.makeText(this, "O Android não abriu o app. Confira o desbloqueio do perfil e atualize a lista.", Toast.LENGTH_LONG).show()
            refresh()
        }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    override fun onDestroy() {
        generation++
        executor.shutdownNow()
        super.onDestroy()
    }

    private fun refresh() {
        val current = ++generation
        all = emptyList()
        state = "Consultando os perfis…"
        filter()
        executor.execute {
            val found = mutableListOf<Row>()
            var paused = false
            var locked = false
            var denied = false
            var count = 0
            try {
                val profiles = launcher.profiles.filter { it != self }
                count = profiles.size
                for (profile in profiles) {
                    try {
                        if (users.isQuietModeEnabled(profile)) {
                            paused = true
                            continue
                        }
                        if (!users.isUserUnlocked(profile)) {
                            locked = true
                            continue
                        }
                        for (info in launcher.getActivityList(null, profile)) {
                            val component = info.componentName
                            if (info.user != profile || component.packageName == packageName ||
                                component.className == "android.app.AppDetailsActivity") continue
                            val title = runCatching { info.label.toString() }.getOrDefault(component.packageName)
                            found.add(Entry(profile, component.packageName, title, info))
                        }
                    } catch (_: RuntimeException) { denied = true }
                }
            } catch (_: RuntimeException) { denied = true }
            val description = when {
                denied -> status(count.coerceAtLeast(1), paused, locked, true)
                count > 0 && found.isEmpty() && !paused && !locked -> "Nenhum app visível. Verifique o perfil no Island."
                else -> status(count, paused, locked, false)
            }
            runOnUiThread {
                if (current == generation && !isDestroyed) {
                    all = found
                    state = description
                    filter()
                }
            }
        }
    }

    private fun filter() {
        shown = catalog(self, all, search.text.toString())
        rows.notifyDataSetChanged()
        message.text = if (shown.isEmpty() && all.isNotEmpty()) "Nenhum app encontrado para essa busca." else state
    }

    private val rows = object : BaseAdapter() {
        override fun getCount() = shown.size
        override fun getItem(position: Int) = shown[position]
        override fun getItemId(position: Int) = position.toLong()
        override fun getView(position: Int, convertView: View?, parent: ViewGroup): View {
            val row = getItem(position)
            val cell = convertView as? TextView ?: label("", 17f).apply {
                gravity = Gravity.CENTER_VERTICAL
                compoundDrawablePadding = dp(12)
                minHeight = dp(64)
            }
            val serial = runCatching { users.getSerialNumberForUser(row.profile) }.getOrDefault(-1L)
            val name = if (row.pkg == BAR) "Abrir IslandBar" else row.label
            cell.text = if (serial >= 0) "$name  ·  Perfil $serial" else name
            cell.setTextColor(if (row.pkg == BAR) green else ink)
            val icon = runCatching { row.target.getBadgedIcon(0) }.getOrNull()
            icon?.setBounds(0, 0, dp(36), dp(36))
            cell.setCompoundDrawablesRelative(icon, null, null, null)
            return cell
        }
    }
}
