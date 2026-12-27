package br.com.itzreal.islandbar.acesso

internal const val BAR = "br.com.itzreal.islandbar"
internal const val ISLAND = "com.oasisfeng.island"

internal data class Entry<T, P>(val profile: P, val pkg: String, val label: String, val target: T)

internal fun <T, P> catalog(self: P, entries: List<Entry<T, P>>, query: String, includeSelf: Boolean = false) =
    entries.asSequence()
        .filter { includeSelf || it.profile != self }
        .filter { it.label.contains(query.trim(), ignoreCase = true) ||
            it.pkg.contains(query.trim(), ignoreCase = true) }
        .distinctBy { it.profile to it.pkg }
        .sortedWith(compareBy({ it.pkg != BAR }, { it.label.lowercase() }))
        .toList()

internal fun status(count: Int, paused: Boolean, locked: Boolean, denied: Boolean): String = when {
    count == 0 -> "Nenhum perfil vinculado visível. Abra o Island para conferir o perfil de trabalho."
    denied -> "O Android limitou o acesso. Confira as configurações do perfil."
    paused -> "Perfil pausado. Ative os apps de trabalho no painel rápido."
    locked -> "Desbloqueie o perfil de trabalho para acessar os apps."
    else -> "Toque em um app para abrir no perfil indicado."
}

internal data class WorkUser(val id: Int, val paused: Boolean)

internal fun managedUsers(raw: String): List<WorkUser> =
    Regex("""UserInfo\{(\d+):[^\n}]*:([0-9a-fA-F]+)\}""").findAll(raw).mapNotNull {
        val id = it.groupValues[1].toIntOrNull() ?: return@mapNotNull null
        val flags = it.groupValues[2].toIntOrNull(16) ?: return@mapNotNull null
        if (id <= 0 || flags and 0x20 == 0) null else WorkUser(id, flags and 0x80 != 0)
    }.distinctBy { it.id }.toList()

internal fun launchers(raw: String): List<String> = raw.lineSequence().map { it.trim() }
    .filter { it.matches(Regex("""[A-Za-z][\w.]+/[.\w$]+""")) }
    .filterNot { it.endsWith("/android.app.AppDetailsActivity") }
    .distinctBy { it.substringBefore('/') }.toList()
