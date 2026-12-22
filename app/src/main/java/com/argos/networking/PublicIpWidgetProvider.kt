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
import org.json.JSONObject

class PublicIpWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        refreshWidgets(context.applicationContext, appWidgetManager, appWidgetIds)
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            AppWidgetManager.ACTION_APPWIDGET_UPDATE, ACTION_REFRESH -> {
                val pendingResult = goAsync()
                val manager = AppWidgetManager.getInstance(context)
                val ids = if (intent.action == ACTION_REFRESH) {
                    manager.getAppWidgetIds(ComponentName(context, PublicIpWidgetProvider::class.java))
                } else {
                    intent.getIntArrayExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS) ?: intArrayOf()
                }
                refreshWidgets(context.applicationContext, manager, ids, pendingResult)
            }
            else -> super.onReceive(context, intent)
        }
    }

    companion object {
        private const val ACTION_REFRESH = "com.argos.networking.action.REFRESH_PUBLIC_IP"
        private val executor = Executors.newSingleThreadExecutor()

        private fun refreshWidgets(
            context: Context,
            manager: AppWidgetManager,
            ids: IntArray,
            pendingResult: BroadcastReceiver.PendingResult? = null
        ) {
            if (ids.isEmpty()) {
                pendingResult?.finish()
                return
            }

            try {
                executor.execute {
                    try {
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
                                } else {
                                    null
                                }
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
                    } finally {
                        pendingResult?.finish()
                    }
                }
            } catch (error: Exception) {
                pendingResult?.finish()
                throw error
            }
        }

        private fun setWidgetActions(context: Context, views: RemoteViews) {
            views.setOnClickPendingIntent(
                R.id.public_ip_refresh,
                PendingIntent.getBroadcast(
                    context,
                    1,
                    Intent(context, PublicIpWidgetProvider::class.java).setAction(ACTION_REFRESH),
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
