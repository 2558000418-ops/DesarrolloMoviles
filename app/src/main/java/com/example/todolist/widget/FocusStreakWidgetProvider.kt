package com.example.todolist.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.todolist.MainActivity
import com.example.todolist.R
import com.example.todolist.model.explainDailySuggestionReason

/**
 * Widget 3: Enfoque y Racha Compacto (Muestra la tarea #1 recomendada con su explicación, racha activa y paleta del usuario).
 */
class FocusStreakWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        Thread {
            try {
                val snapshot = WidgetThemeAndRenderer.loadSnapshot(context)
                appWidgetIds.forEach { id ->
                    appWidgetManager.updateAppWidget(id, createViews(context, snapshot))
                }
            } catch (_: Exception) {
                // Conserva la última vista válida
            } finally {
                pendingResult.finish()
            }
        }.start()
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (
            action == TodayWidgetProvider.ACTION_REFRESH ||
            action == Intent.ACTION_LOCALE_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == Intent.ACTION_DATE_CHANGED ||
            action == Intent.ACTION_TIME_CHANGED
        ) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, FocusStreakWidgetProvider::class.java))
            if (ids.isNotEmpty()) onUpdate(context, manager, ids)
        } else {
            super.onReceive(context, intent)
        }
    }

    private fun createViews(context: Context, snapshot: WidgetSnapshotData): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_focus_streak)
        val colors = snapshot.colors
        val strings = snapshot.strings
        val topTask = snapshot.pendingTasksRanked.firstOrNull()

        views.setImageViewBitmap(
            R.id.focus_widget_container_bg,
            WidgetThemeAndRenderer.renderContainerBackgroundBitmap(480, 340, colors, 46f)
        )
        views.setImageViewBitmap(
            R.id.focus_widget_add_pill_bg,
            WidgetThemeAndRenderer.renderAddPillButtonBitmap(108, 68, colors)
        )

        views.setTextViewText(R.id.focus_widget_header, "🔥 ${strings.todaySummary}")
        views.setTextColor(R.id.focus_widget_header, colors.headerText)

        val statsText = "✓ ${snapshot.completedTodayCount} • ⏳ ${snapshot.pendingTasksRanked.size} • 🔥 ${snapshot.streakDays}d"
        views.setTextViewText(R.id.focus_widget_stats, statsText)
        views.setTextColor(R.id.focus_widget_stats, colors.secondaryText)

        if (topTask != null) {
            val pillColor = WidgetThemeAndRenderer.resolveTaskPillColor(topTask, 0, colors)
            views.setImageViewBitmap(
                R.id.focus_widget_top_bg,
                WidgetThemeAndRenderer.renderTaskPillBackgroundBitmap(440, 120, pillColor, 28f)
            )
            views.setTextViewText(R.id.focus_widget_task_title, "⊙ ${topTask.title}")
            val reason = explainDailySuggestionReason(
                topTask,
                snapshot.pendingTasksRanked,
                snapshot.today.toString()
            )
            val timeSuffix = if (topTask.time.isNotBlank()) " (${topTask.time})" else ""
            views.setTextViewText(R.id.focus_widget_task_reason, "$reason$timeSuffix")
        } else {
            views.setImageViewBitmap(
                R.id.focus_widget_top_bg,
                WidgetThemeAndRenderer.renderTaskPillBackgroundBitmap(440, 110, colors.primaryAccent, 28f)
            )
            views.setTextViewText(R.id.focus_widget_task_title, "✓ ${strings.noTasksForDay}")
            views.setTextViewText(R.id.focus_widget_task_reason, colors.activePalette.name)
        }

        val openTodayIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_START_TAB, "0")
        }
        val openTodayPending = PendingIntent.getActivity(
            context,
            941,
            openTodayIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val openTasksIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_START_TAB, "1")
        }
        val openTasksPending = PendingIntent.getActivity(
            context,
            942,
            openTasksIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val newTaskIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_START_TAB, "0")
            putExtra(MainActivity.EXTRA_FOCUS_QUICK_ADD, true)
        }
        val newTaskPending = PendingIntent.getActivity(
            context,
            943,
            newTaskIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        views.setOnClickPendingIntent(R.id.focus_widget_root, openTodayPending)
        views.setOnClickPendingIntent(R.id.focus_widget_top_card, openTodayPending)
        views.setOnClickPendingIntent(R.id.focus_widget_open_today, openTodayPending)
        views.setOnClickPendingIntent(R.id.focus_widget_open_tasks, openTasksPending)
        views.setOnClickPendingIntent(R.id.focus_widget_add_btn, newTaskPending)

        views.setTextViewText(R.id.focus_widget_open_today, "${strings.goToToday} →")
        views.setTextColor(R.id.focus_widget_open_today, colors.secondaryText)
        views.setTextViewText(R.id.focus_widget_open_tasks, "${strings.navMyTasks} →")
        views.setTextColor(R.id.focus_widget_open_tasks, colors.secondaryText)

        return views
    }
}
