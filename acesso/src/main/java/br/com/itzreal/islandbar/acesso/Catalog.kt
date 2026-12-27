package br.com.itzreal.islandbar.acesso

internal const val BAR = "br.com.itzreal.islandbar"
internal const val ISLAND = "com.oasisfeng.island"

internal data class Entry<T, P>(val profile: P, val pkg: String, val label: String, val target: T)

internal fun <T, P> catalog(self: P, entries: List<Entry<T, P>>, query: String) =
    entries.asSequence()
        .filter { it.profile != self }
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
