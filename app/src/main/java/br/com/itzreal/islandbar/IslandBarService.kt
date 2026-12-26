package br.com.itzreal.islandbar

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.IBinder
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat

class IslandBarService : Service() {

    companion object {
        const val CHANNEL_ID = "islandbar_permanent"
        const val NOTIFICATION_ID = 2401
        const val ACTION_REFRESH = "br.com.itzreal.islandbar.ACTION_REFRESH"
        const val ACTION_STOP = "br.com.itzreal.islandbar.ACTION_STOP"
        const val ACTION_RESTORE_BAR = "br.com.itzreal.islandbar.ACTION_RESTORE_BAR"

        private val COLLAPSED_ICON_IDS = intArrayOf(
            R.id.slot_icon_0,
            R.id.slot_icon_1,
            R.id.slot_icon_2,
            R.id.slot_icon_3,
            R.id.slot_icon_4
        )

        private val EXPANDED_SLOT_IDS = intArrayOf(
            R.id.exp_slot_0, R.id.exp_slot_1, R.id.exp_slot_2, R.id.exp_slot_3, R.id.exp_slot_4,
            R.id.exp_slot_5, R.id.exp_slot_6, R.id.exp_slot_7, R.id.exp_slot_8, R.id.exp_slot_9
        )

        private val EXPANDED_ICON_IDS = intArrayOf(
            R.id.exp_icon_0, R.id.exp_icon_1, R.id.exp_icon_2, R.id.exp_icon_3, R.id.exp_icon_4,
            R.id.exp_icon_5, R.id.exp_icon_6, R.id.exp_icon_7, R.id.exp_icon_8, R.id.exp_icon_9
        )

        private val EXPANDED_LABEL_IDS = intArrayOf(
            R.id.exp_label_0, R.id.exp_label_1, R.id.exp_label_2, R.id.exp_label_3, R.id.exp_label_4,
            R.id.exp_label_5, R.id.exp_label_6, R.id.exp_label_7, R.id.exp_label_8, R.id.exp_label_9
        )
    }

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP || !Prefs.isEnabled(this)) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        val notification = buildNotification()
        startForeground(NOTIFICATION_ID, notification)
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        if (Prefs.isEnabled(this)) {
            scheduleRestart()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (Prefs.isEnabled(this)) {
            scheduleRestart()
        }
    }

    private fun scheduleRestart() {
        val restartIntent = Intent(applicationContext, BootReceiver::class.java).apply {
            action = ACTION_RESTORE_BAR
        }
        val pi = PendingIntent.getBroadcast(
            applicationContext,
            9901,
            restartIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val alarm = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarm.set(AlarmManager.ELAPSED_REALTIME, SystemClock.elapsedRealtime() + 1200L, pi)
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.channel_desc)
                setShowBadge(false)
                enableLights(false)
                enableVibration(false)
                setSound(null, null)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val pm = packageManager
        val pinned = Prefs.getPinnedPackages(this)
        val resolved = pinned.mapNotNull { pkg ->
            val launch = pm.getLaunchIntentForPackage(pkg) ?: return@mapNotNull null
            try {
                val info = pm.getApplicationInfo(pkg, 0)
                val label = pm.getApplicationLabel(info).toString()
                val icon = drawableToBitmap(pm.getApplicationIcon(info), 96)
                Triple(pkg, label, Pair(icon, launch))
            } catch (_: Exception) {
                null
            }
        }

        val settingsIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val settingsPi = PendingIntent.getActivity(
            this,
            5000,
            settingsIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val collapsed = RemoteViews(packageName, R.layout.notification_bar_collapsed)
        collapsed.setOnClickPendingIntent(R.id.btn_open_settings, settingsPi)

        for (i in COLLAPSED_ICON_IDS.indices) {
            val viewId = COLLAPSED_ICON_IDS[i]
            if (i < resolved.size) {
                val item = resolved[i]
                val launchIntent = item.third.second.apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                }
                val pi = PendingIntent.getActivity(
                    this,
                    100 + i,
                    launchIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                collapsed.setViewVisibility(viewId, View.VISIBLE)
                collapsed.setImageViewBitmap(viewId, item.third.first)
                collapsed.setOnClickPendingIntent(viewId, pi)
            } else {
                collapsed.setViewVisibility(viewId, View.GONE)
            }
        }

        val expanded = RemoteViews(packageName, R.layout.notification_bar_expanded)
        expanded.setOnClickPendingIntent(R.id.btn_open_settings_exp, settingsPi)
        expanded.setViewVisibility(R.id.row_2, if (resolved.size > 5) View.VISIBLE else View.GONE)

        for (i in EXPANDED_SLOT_IDS.indices) {
            val slotId = EXPANDED_SLOT_IDS[i]
            if (i < resolved.size) {
                val item = resolved[i]
                val launchIntent = item.third.second.apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                }
                val pi = PendingIntent.getActivity(
                    this,
                    200 + i,
                    launchIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                expanded.setViewVisibility(slotId, View.VISIBLE)
                expanded.setImageViewBitmap(EXPANDED_ICON_IDS[i], item.third.first)
                expanded.setTextViewText(EXPANDED_LABEL_IDS[i], item.second)
                expanded.setOnClickPendingIntent(slotId, pi)
            } else {
                expanded.setViewVisibility(slotId, View.GONE)
            }
        }

        val deleteIntent = Intent(this, BootReceiver::class.java).apply {
            action = ACTION_RESTORE_BAR
        }
        val deletePi = PendingIntent.getBroadcast(
            this,
            9902,
            deleteIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_bar)
            .setCustomContentView(collapsed)
            .setCustomBigContentView(expanded)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(settingsPi)
            .setDeleteIntent(deletePi)
            .build()
    }

    private fun drawableToBitmap(drawable: Drawable, sizePx: Int): Bitmap {
        if (drawable is BitmapDrawable && drawable.bitmap != null) {
            val src = drawable.bitmap
            return if (src.width > sizePx || src.height > sizePx) {
                Bitmap.createScaledBitmap(src, sizePx, sizePx, true)
            } else {
                src
            }
        }
        val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bmp
    }
}
