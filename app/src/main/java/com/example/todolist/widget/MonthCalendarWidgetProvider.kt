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
import java.time.YearMonth

/**
 * Widget 2: Calendario Mensual Visual con Cuadrícula y Píldoras de Color (idéntico a la tarjeta izquierda de referencia),
 * adaptable a la paleta activa del usuario y con navegación interactiva de meses (< y >).
 */
class MonthCalendarWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pendingResult = goAsync()
        Thread {
            try {
                val snapshot = WidgetThemeAndRenderer.loadSnapshot(context)
                val monthOffset = WidgetPreferencesStore.getCalendarMonthOffset(context)
                val visibleMonth = YearMonth.from(snapshot.today).plusMonths(monthOffset.toLong())
                appWidgetIds.forEach { id ->
                    appWidgetManager.updateAppWidget(id, createViews(context, snapshot, visibleMonth))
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
        when (action) {
            ACTION_PREV_MONTH -> {
                val current = WidgetPreferencesStore.getCalendarMonthOffset(context)
                WidgetPreferencesStore.setCalendarMonthOffset(context, current - 1)
                triggerUpdate(context)
            }
            ACTION_NEXT_MONTH -> {
                val current = WidgetPreferencesStore.getCalendarMonthOffset(context)
                WidgetPreferencesStore.setCalendarMonthOffset(context, current + 1)
                triggerUpdate(context)
            }
            ACTION_RESET_MONTH,
            TodayWidgetProvider.ACTION_REFRESH,
            Intent.ACTION_LOCALE_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIME_CHANGED -> {
                if (action == ACTION_RESET_MONTH) {
                    WidgetPreferencesStore.setCalendarMonthOffset(context, 0)
                }
                triggerUpdate(context)
            }
            else -> super.onReceive(context, intent)
        }
    }

    private fun triggerUpdate(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val ids = manager.getAppWidgetIds(ComponentName(context, MonthCalendarWidgetProvider::class.java))
        if (ids.isNotEmpty()) onUpdate(context, manager, ids)
    }

    private fun createViews(
        context: Context,
        snapshot: WidgetSnapshotData,
        visibleMonth: YearMonth
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_month_calendar)
        val colors = snapshot.colors
        val strings = snapshot.strings

        views.setImageViewBitmap(
            R.id.cal_widget_container_bg,
            WidgetThemeAndRenderer.renderContainerBackgroundBitmap(880, 780, colors, 48f)
        )
        views.setImageViewBitmap(
            R.id.cal_widget_add_pill_bg,
            WidgetThemeAndRenderer.renderAddPillButtonBitmap(108, 68, colors)
        )

        val monthTitle = WidgetThemeAndRenderer.formatMonthYearHeader(visibleMonth, snapshot.language.code)
        views.setTextViewText(R.id.cal_widget_month_title, monthTitle)
        views.setTextColor(R.id.cal_widget_month_title, colors.headerText)
        views.setTextColor(R.id.cal_widget_prev_month, colors.secondaryText)
        views.setTextColor(R.id.cal_widget_next_month, colors.secondaryText)

        views.setImageViewBitmap(
            R.id.cal_widget_grid_image,
            WidgetThemeAndRenderer.renderMonthCalendarGridBitmap(snapshot, visibleMonth, 840, 680)
        )

        // Navegación interactiva al mes anterior / siguiente desde el propio widget
        val prevIntent = Intent(context, MonthCalendarWidgetProvider::class.java).apply {
            action = ACTION_PREV_MONTH
        }
        views.setOnClickPendingIntent(
            R.id.cal_widget_prev_month,
            PendingIntent.getBroadcast(
                context,
                841,
                prevIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        )

        val nextIntent = Intent(context, MonthCalendarWidgetProvider::class.java).apply {
            action = ACTION_NEXT_MONTH
        }
        views.setOnClickPendingIntent(
            R.id.cal_widget_next_month,
            PendingIntent.getBroadcast(
                context,
                842,
                nextIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        )

        // Tocar el título del mes o la cuadrícula abre la pestaña de Calendario (Tab 2)
        val openCalendarIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_START_TAB, "2")
        }
        val openCalendarPending = PendingIntent.getActivity(
            context,
            843,
            openCalendarIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.cal_widget_month_title, openCalendarPending)
        views.setOnClickPendingIntent(R.id.cal_widget_grid_image, openCalendarPending)

        // Botón píldora (+) para crear nueva tarea rápidamente
        val newTaskIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_START_TAB, "0")
            putExtra(MainActivity.EXTRA_FOCUS_QUICK_ADD, true)
        }
        views.setContentDescription(R.id.cal_widget_add_task, strings.addTaskShort)
        views.setOnClickPendingIntent(
            R.id.cal_widget_add_task,
            PendingIntent.getActivity(
                context,
                844,
                newTaskIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        )

        return views
    }

    companion object {
        const val ACTION_PREV_MONTH = "com.example.todolist.widget.CALENDAR_PREV_MONTH"
        const val ACTION_NEXT_MONTH = "com.example.todolist.widget.CALENDAR_NEXT_MONTH"
        const val ACTION_RESET_MONTH = "com.example.todolist.widget.CALENDAR_RESET_MONTH"
    }
}
