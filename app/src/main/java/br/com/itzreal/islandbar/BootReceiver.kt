package br.com.itzreal.islandbar

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val relevant = action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_LOCKED_BOOT_COMPLETED ||
            action == Intent.ACTION_USER_UNLOCKED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == IslandBarService.ACTION_RESTORE_BAR

        if (relevant && Prefs.isEnabled(context)) {
            val serviceIntent = Intent(context, IslandBarService::class.java).apply {
                this.action = IslandBarService.ACTION_REFRESH
            }
            try {
                ContextCompat.startForegroundService(context, serviceIntent)
            } catch (_: Exception) {
                // Em alguns estados restritos do boot, tenta novamente no USER_UNLOCKED
            }
        }
    }
}
