package com.argos.networking

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong
import org.json.JSONObject

private const val ACTION_REFRESH_PUBLIC_IP = "com.argos.networking.action.REFRESH_PUBLIC_IP"
private const val USER_REFRESH_COOLDOWN_MS = 15000L

class PublicIpWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        refreshWidgets(context.applicationContext, appWidgetManager, appWidgetIds)
    }

    companion object {
        private val executor = Executors.newSingleThreadExecutor()

        internal fun refreshAllWidgets(context: Context) {
            val appContext = context.applicationContext
            val manager = AppWidgetManager.getInstance(appContext)
            val ids = manager.getAppWidgetIds(ComponentName(appContext, PublicIpWidgetProvider::class.java))
            refreshWidgets(appContext, manager, ids)
        }

        private fun refreshWidgets(context: Context, manager: AppWidgetManager, ids: IntArray) {
            if (ids.isEmpty()) return

            executor.execute {
                val views = RemoteViews(context.packageName, R.layout.public_ip_widget)
                views.setTextViewText(R.id.public_ip_value, "Refreshing…")
                setWidgetActions(context, views)
                ids.forEach { manager.updateAppWidget(it, views) }

                val ip = runCatching {
                    val connection = (URL("https://ipwho.is/").openConnection() as HttpURLConnection).apply {
                        requestMethod = "GET"
                        connectTimeout = 8000
                        readTimeout = 8000
                        setRequestProperty("Accept", "application/json")
                    }
                    try {
                        val response = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
                        val json = JSONObject(response)
                        if (json.optBoolean("success", false)) {
                            json.optString("ip").takeIf { it.isNotBlank() }
                        } else null
                    } finally {
                        connection.disconnect()
                    }
                }.getOrNull() ?: "Unavailable"

                val updated = RemoteViews(context.packageName, R.layout.public_ip_widget)
                updated.setTextViewText(R.id.public_ip_value, ip)
                updated.setTextViewText(
                    R.id.public_ip_status,
                    if (ip == "Unavailable") "Tap refresh to try again" else "Public IP address"
                )
                setWidgetActions(context, updated)
                ids.forEach { manager.updateAppWidget(it, updated) }
            }
        }

        private fun setWidgetActions(context: Context, views: RemoteViews) {
            views.setOnClickPendingIntent(
                R.id.public_ip_refresh,
                PendingIntent.getBroadcast(
                    context,
                    1,
                    Intent(context, PublicIpWidgetRefreshReceiver::class.java)
                        .setAction(ACTION_REFRESH_PUBLIC_IP),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            views.setOnClickPendingIntent(
                R.id.public_ip_open,
                PendingIntent.getActivity(
                    context,
                    2,
                    Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
        }
    }
}

/**
 * Receives only the widget refresh button's explicit in-app action.
 * The manifest marks this receiver as non-exported.
 */
class PublicIpWidgetRefreshReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_REFRESH_PUBLIC_IP) return

        val now = System.currentTimeMillis()
        while (true) {
            val previous = lastRefreshAt.get()
            if (now - previous < USER_REFRESH_COOLDOWN_MS) return
            if (lastRefreshAt.compareAndSet(previous, now)) break
        }
        PublicIpWidgetProvider.refreshAllWidgets(context)
    }

    companion object {
        private val lastRefreshAt = AtomicLong(0L)
    }
}
