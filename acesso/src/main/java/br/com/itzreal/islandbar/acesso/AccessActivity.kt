package br.com.itzreal.islandbar.acesso

import android.app.Activity
import android.content.ComponentName
import android.app.AlertDialog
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

private data class Target(val activity: LauncherActivityInfo? = null, val remote: String? = null)
private typealias Row = Entry<Target, Int>

class AccessActivity : Activity() {
    private val launcher by lazy { getSystemService(LAUNCHER_APPS_SERVICE) as LauncherApps }
    private val users by lazy { getSystemService(USER_SERVICE) as UserManager }
    private val self = android.os.Process.myUserHandle()
    private val managed by lazy { runCatching { users.isManagedProfile }.getOrDefault(false) }
    private val selfId = self.hashCode()
    private var preferBridge = false
    private lateinit var bridge: Bridge
    private lateinit var connect: Button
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
        body.addView(label("Island Acesso 2", 23f).apply { setTypeface(null, Typeface.BOLD) })
        val actions = LinearLayout(this)
        fun addButton(title: String, action: () -> Unit) {
            actions.addView(Button(this).apply {
                text = title
                isAllCaps = false
                setTextColor(green)
                setOnClickListener { action() }
            }, LinearLayout.LayoutParams(0, -2, 1f))
        }
        addButton("Abrir Island") { openManager() }
        addButton("Atualizar") {
            search.text.clear()
            refresh()
            Toast.makeText(this, "Consultando os perfis…", Toast.LENGTH_SHORT).show()
        }
        body.addView(actions)
        connect = Button(this).apply {
            text = "Usar Shizuku"
            isAllCaps = false
            setTextColor(green)
            setOnClickListener {
                if (bridge.service != null) {
                    preferBridge = !preferBridge
                    refresh()
                } else {
                    preferBridge = true
                    bridge.connect(true)
                }
            }
        }
        body.addView(connect)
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
                openRow(row)
            }
        }
        body.addView(list, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(body)
        bridge = Bridge(this) { error ->
            if (error != null) {
                preferBridge = false
                message.text = error
                connect.text = "Usar Shizuku"
                Toast.makeText(this, error, Toast.LENGTH_LONG).show()
            } else {
                preferBridge = true
                search.text.clear()
                refresh()
            }
        }
        bridge.listen()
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
        bridge.close()
        executor.shutdownNow()
        super.onDestroy()
    }

    private fun openManager() {
        for (pkg in listOf(ISLAND, "com.oasisfeng.island.fdroid")) {
            val intent = runCatching { packageManager.getLaunchIntentForPackage(pkg) }.getOrNull()
            if (intent != null && runCatching { startActivity(intent) }.isSuccess) return
        }
        val bar = all.filter { it.pkg == BAR }.singleOrNull()
        AlertDialog.Builder(this)
            .setTitle("Island sem atalho neste perfil")
            .setMessage("O Android não disponibilizou o gerenciador aqui. Você pode abrir os aplicativos pela lista ou consultar as contas de trabalho.")
            .setPositiveButton(if (bar != null) "Abrir IslandBar" else "Ver contas") { _, _ ->
                if (bar != null) openRow(bar) else safely { startActivity(Intent(Settings.ACTION_SYNC_SETTINGS)) }
            }
            .setNegativeButton("Voltar", null).show()
    }

    private fun openRow(row: Row) {
        val native = row.target.activity
        if (native != null && (!preferBridge || row.target.remote == null)) {
            if (native.user == self && !managed) return
            try {
                if (native.user == self) startActivity(Intent.makeMainActivity(native.componentName))
                else launcher.startMainActivity(native.componentName, native.user, null, null)
                return
            } catch (_: RuntimeException) {
                if (row.target.remote == null) {
                    message.text = "A abertura normal falhou. Tente Usar Shizuku."
                    return
                }
            }
        }
        val remote = row.target.remote ?: return
        val service = bridge.service
        if (service == null) {
            message.text = "Conecte o Shizuku e atualize a lista."
            return
        }
        message.text = "Abrindo ${row.label} no perfil ${row.profile}…"
        executor.execute {
            val error = runCatching { service.openApp(row.profile, remote) }.getOrNull()
                ?: "Conexão interrompida. Atualize a lista."
            runOnUiThread { if (!isDestroyed) message.text = error.ifEmpty { state } }
        }
    }

    private fun refresh() {
        val current = ++generation
        val remote = if (preferBridge) bridge.service else null
        connect.text = if (remote == null) "Usar Shizuku" else "Shizuku ativo · usar consulta normal"
        all = emptyList()
        state = "Consultando os perfis…"
        filter()
        executor.execute {
            val found = linkedMapOf<Pair<Int,String>, Row>()
            val warnings = linkedSetOf<String>()
            val profiles = linkedSetOf<UserHandle>()
            if (managed) profiles.add(self)
            runCatching { profiles.addAll(launcher.profiles) }
            runCatching { profiles.addAll(users.userProfiles) }
            if (!managed) profiles.remove(self)
            for (profile in profiles) {
                if (runCatching { users.isQuietModeEnabled(profile) }.getOrNull() == true) {
                    warnings.add("Perfil pausado. Ative os apps de trabalho.")
                    continue
                }
                if (runCatching { users.isUserUnlocked(profile) }.getOrNull() == false) {
                    warnings.add("Desbloqueie o perfil de trabalho.")
                    continue
                }
                val apps = runCatching { launcher.getActivityList(null, profile) }.getOrNull()
                if (apps == null) {
                    warnings.add("Consulta normal limitada pelo Android.")
                    continue
                }
                for (info in apps) {
                    val pkg = info.componentName.packageName
                    if (info.user != profile || pkg == packageName || pkg == "br.com.itzreal.islandbar.acesso" ||
                        info.componentName.className == "android.app.AppDetailsActivity") continue
                    val label = runCatching { info.label.toString() }.getOrDefault(pkg)
                    val id = profile.hashCode()
                    found[id to pkg] = Entry(id, pkg, label, Target(info))
                }
            }
            if (remote != null) {
                val data = runCatching { remote.catalog() }.getOrNull()
                if (data == null) warnings.add("Shizuku desconectado.")
                for (line in data.orEmpty().lines()) {
                    val id = line.substringBefore('\t').toIntOrNull()
                    if (id == null) { if (line.isNotBlank()) warnings.add(line); continue }
                    if (id == selfId && !managed) continue
                    val component = line.substringAfter('\t')
                    val pkg = ComponentName.unflattenFromString(component)?.packageName ?: continue
                    if (pkg == packageName || pkg == "br.com.itzreal.islandbar.acesso") continue
                    val local = found[id to pkg]
                    val label = local?.label ?: runCatching {
                        packageManager.getApplicationLabel(packageManager.getApplicationInfo(pkg, 0)).toString()
                    }.getOrDefault(pkg)
                    found[id to pkg] = Entry(id, pkg, label, Target(local?.target?.activity, component))
                }
            }
            val remoteCount = found.values.count { it.target.remote != null }
            val description = when {
                found.isNotEmpty() -> "${found.size} apps · " + (if (managed) "dentro do perfil de trabalho" else "perfil de trabalho") +
                    (if (remote != null) " · $remoteCount via Shizuku" else "") + (if (warnings.isEmpty()) "" else "\n" + warnings.first())
                warnings.isNotEmpty() -> warnings.joinToString(" ")
                profiles.isEmpty() -> "O Android não mostrou o perfil de trabalho. Toque em Usar Shizuku."
                else -> "Perfil encontrado, sem atalhos visíveis. Toque em Usar Shizuku."
            }
            runOnUiThread {
                if (current == generation && !isDestroyed) {
                    all = found.values.toList()
                    state = description
                    filter()
                }
            }
        }
    }

    private fun filter() {
        shown = catalog(selfId, all, search.text.toString(), managed)
        rows.notifyDataSetChanged()
        search.isEnabled = all.isNotEmpty()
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
            val serial = row.profile
            val name = if (row.pkg == BAR) "Abrir IslandBar" else row.label
            cell.text = if (serial >= 0) "$name  ·  Perfil $serial" else name
            cell.setTextColor(if (row.pkg == BAR) green else ink)
            val icon = runCatching { row.target.activity?.getBadgedIcon(0) ?: packageManager.getApplicationIcon(row.pkg) }.getOrNull()
            icon?.setBounds(0, 0, dp(36), dp(36))
            cell.setCompoundDrawablesRelative(icon, null, null, null)
            return cell
        }
    }
}
