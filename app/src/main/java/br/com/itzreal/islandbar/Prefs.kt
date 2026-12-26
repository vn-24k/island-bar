package br.com.itzreal.islandbar

import android.content.Context

object Prefs {
    private const val PREF_NAME = "islandbar_prefs"
    private const val KEY_ENABLED = "bar_enabled"
    private const val KEY_PACKAGES = "pinned_packages"
    const val MAX_APPS = 10

    private fun sp(ctx: Context) = ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)

    fun isEnabled(ctx: Context): Boolean = sp(ctx).getBoolean(KEY_ENABLED, true)

    fun setEnabled(ctx: Context, enabled: Boolean) {
        sp(ctx).edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    fun getPinnedPackages(ctx: Context): List<String> {
        val raw = sp(ctx).getString(KEY_PACKAGES, "") ?: ""
        if (raw.isBlank()) return emptyList()
        return raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(MAX_APPS)
    }

    fun setPinnedPackages(ctx: Context, packages: List<String>) {
        val clean = packages.map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(MAX_APPS)
        sp(ctx).edit().putString(KEY_PACKAGES, clean.joinToString(",")).apply()
    }

    fun hasSavedSelection(ctx: Context): Boolean = sp(ctx).contains(KEY_PACKAGES)
}
