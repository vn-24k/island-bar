package br.com.itzreal.islandbar.acesso

import java.util.concurrent.TimeUnit
import kotlin.system.exitProcess

/** Serviço local de catálogo. Não aceita comandos ou argumentos de terminal da interface. */
class ProfileApps : IProfileApps.Stub() {
    private val known = mutableSetOf<Pair<Int, String>>()

    private fun runTool(tool: String, vararg args: String): String {
        val p = ProcessBuilder(listOf("/system/bin/$tool") + args).redirectErrorStream(true).start()
        val output = StringBuilder()
        val reader = kotlin.concurrent.thread(isDaemon = true) {
            runCatching { p.inputStream.bufferedReader().useLines { lines ->
                lines.forEach { if (output.length < 240000) output.appendLine(it) }
            } }
        }
        if (!p.waitFor(12, TimeUnit.SECONDS)) {
            p.destroyForcibly()
            error("Tempo de consulta esgotado.")
        }
        reader.join(1500)
        check(!reader.isAlive)
        val result = output.toString()
        check(p.exitValue() == 0 && !result.contains("SecurityException")) {
            "O Android recusou a consulta ou a abertura."
        }
        return result
    }

    private fun profiles() = managedUsers(runTool("pm", "list", "users"))
    private fun activities(id: Int) = launchers(runTool("cmd", "package", "query-activities",
        "--components", "--user", id.toString(), "-a", "android.intent.action.MAIN",
        "-c", "android.intent.category.LAUNCHER"))

    @Synchronized override fun catalog(): String {
        known.clear()
        return runCatching {
            val result = mutableListOf<String>()
            val users = profiles()
            if (users.isEmpty()) return "Aviso: nenhum perfil de trabalho identificado pelo Shizuku."
            for (user in users) {
                if (user.paused) {
                    result.add("Perfil ${user.id} pausado. Ative os apps de trabalho.")
                    continue
                }
                val apps = runCatching { activities(user.id) }.getOrNull()
                if (apps.isNullOrEmpty()) {
                    result.add("Perfil ${user.id} sem atalhos disponíveis. Verifique o desbloqueio.")
                    continue
                }
                for (name in apps) {
                    known.add(user.id to name)
                    result.add("${user.id}\t$name")
                }
            }
            result.joinToString("\n")
        }.getOrElse { "O Android recusou a consulta pelo Shizuku." }
    }

    @Synchronized override fun openApp(profile: Int, component: String): String {
        if ((profile to component) !in known) return "Atualize a lista antes de abrir."
        return runCatching {
            check(profiles().any { it.id == profile && !it.paused })
            check(component in activities(profile))
            val output = runTool("am", "start", "-W", "--user", profile.toString(),
                "-a", "android.intent.action.MAIN", "-c", "android.intent.category.LAUNCHER",
                "-f", "0x10200000", "-n", component)
            if (output.contains("Status: ok") && !output.contains("Error:")) ""
            else "O Android não confirmou a abertura. Confira se o perfil está desbloqueado."
        }.getOrElse { "O perfil ou o app ficou indisponível. Atualize a lista." }
    }

    override fun destroy() { exitProcess(0) }
}
