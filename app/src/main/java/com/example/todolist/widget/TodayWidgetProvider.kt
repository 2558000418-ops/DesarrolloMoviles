package com.example.todolist.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import com.example.todolist.MainActivity
import com.example.todolist.R

/**
 * Widget 1: Agenda de Hoy con Píldoras de Color (Estilo tarjetas redondeadas con la paleta activa del usuario).
 */
class TodayWidgetProvider : AppWidgetProvider() {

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
                // En caso de error inesperado conserva la última vista válida
            } finally {
                pendingResult.finish()
            }
        }.start()
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (
            action == ACTION_REFRESH ||
            action == Intent.ACTION_LOCALE_CHANGED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == Intent.ACTION_DATE_CHANGED ||
            action == Intent.ACTION_TIME_CHANGED
        ) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, TodayWidgetProvider::class.java))
            if (ids.isNotEmpty()) onUpdate(context, manager, ids)
        } else {
            super.onReceive(context, intent)
        }
    }

    private fun createViews(context: Context, snapshot: WidgetSnapshotData): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_today)
        val colors = snapshot.colors
        val strings = snapshot.strings
        val tasks = snapshot.pendingTasksRanked

        // Fondo redondeado con el color de la paleta activa del usuario
        views.setImageViewBitmap(
            R.id.widget_container_bg,
            WidgetThemeAndRenderer.renderContainerBackgroundBitmap(520, 620, colors, 46f)
        )
        views.setImageViewBitmap(
            R.id.widget_add_pill_bg,
            WidgetThemeAndRenderer.renderAddPillButtonBitmap(112, 72, colors)
        )

        val dateHeader = WidgetThemeAndRenderer.formatShortDayHeader(snapshot.today, snapshot.language.code)
        views.setTextViewText(R.id.widget_title, dateHeader)
        views.setTextColor(R.id.widget_title, colors.headerText)

        val subtitleText = "${strings.pendingLabel}: ${tasks.size} • ${colors.activePalette.name}"
        views.setTextViewText(R.id.widget_pending, subtitleText)
        views.setTextColor(R.id.widget_pending, colors.secondaryText)

        views.setContentDescription(
            R.id.widget_root,
            "$dateHeader. ${strings.pendingLabel}: ${tasks.size}"
        )

        val cardSlots = listOf(
            QuadSlot(R.id.widget_pill_card_1, R.id.widget_pill_bg_1, R.id.widget_task_one, R.id.widget_task_sub_1),
            QuadSlot(R.id.widget_pill_card_2, R.id.widget_pill_bg_2, R.id.widget_task_two, R.id.widget_task_sub_2),
            QuadSlot(R.id.widget_pill_card_3, R.id.widget_pill_bg_3, R.id.widget_task_three, R.id.widget_task_sub_3),
            QuadSlot(R.id.widget_pill_card_4, R.id.widget_pill_bg_4, R.id.widget_task_four, R.id.widget_task_sub_4)
        )

        val openTodayIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_START_TAB, "0")
        }
        val openTodayPending = PendingIntent.getActivity(
            context,
            741,
            openTodayIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (tasks.isEmpty()) {
            val first = cardSlots[0]
            views.setViewVisibility(first.cardId, View.VISIBLE)
            views.setImageViewBitmap(
                first.bgId,
                WidgetThemeAndRenderer.renderTaskPillBackgroundBitmap(460, 96, colors.primaryAccent, 28f)
            )
            views.setTextViewText(first.titleId, "✓ ${strings.noTasksForDay}")
            views.setViewVisibility(first.subId, View.GONE)
            views.setContentDescription(first.cardId, strings.noTasksForDay)
            views.setOnClickPendingIntent(first.cardId, openTodayPending)

            cardSlots.drop(1).forEach { slot ->
                views.setViewVisibility(slot.cardId, View.GONE)
            }
        } else {
            cardSlots.forEachIndexed { idx, slot ->
                val task = tasks.getOrNull(idx)
                if (task == null) {
                    views.setViewVisibility(slot.cardId, View.GONE)
                } else {
                    views.setViewVisibility(slot.cardId, View.VISIBLE)
                    val pillColor = WidgetThemeAndRenderer.resolveTaskPillColor(task, idx, colors)
                    views.setImageViewBitmap(
                        slot.bgId,
                        WidgetThemeAndRenderer.renderTaskPillBackgroundBitmap(460, 110, pillColor, 28f)
                    )

                    val prefix = when {
                        task.priority >= 2 || task.subtasks.isNotEmpty() -> "⊙ "
                        task.isPinned -> "📌 "
                        else -> ""
                    }
                    views.setTextViewText(slot.titleId, "$prefix${task.title}")

                    val subParts = mutableListOf<String>()
                    if (task.time.isNotBlank()) subParts += task.time
                    if (task.dueDate.isNotBlank() && task.dueDate != snapshot.today.toString()) {
                        subParts += task.dueDate
                    } else if (task.category.isNotBlank()) {
                        subParts += task.category
                    }
                    val subLine = subParts.joinToString(" • ")

                    if (subLine.isNotBlank()) {
                        views.setTextViewText(slot.subId, subLine)
                        views.setViewVisibility(slot.subId, View.VISIBLE)
                    } else {
                        views.setViewVisibility(slot.subId, View.GONE)
                    }

                    views.setContentDescription(slot.cardId, "${task.title}. $subLine")
                    views.setOnClickPendingIntent(slot.cardId, openTodayPending)
                }
            }
        }

        views.setOnClickPendingIntent(R.id.widget_root, openTodayPending)
        views.setOnClickPendingIntent(R.id.widget_open, openTodayPending)
        views.setTextViewText(R.id.widget_open, "${strings.goToToday} →")
        views.setTextColor(R.id.widget_open, colors.secondaryText)
        views.setContentDescription(R.id.widget_open, strings.goToToday)

        val newTaskIntent = Intent(context, MainActivity::class.java).apply {
            action = Intent.ACTION_MAIN
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(MainActivity.EXTRA_START_TAB, "0")
            putExtra(MainActivity.EXTRA_FOCUS_QUICK_ADD, true)
        }
        views.setContentDescription(R.id.widget_new_task, strings.addTaskShort)
        views.setOnClickPendingIntent(
            R.id.widget_new_task,
            PendingIntent.getActivity(
                context,
                742,
                newTaskIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        )

        return views
    }

    private data class QuadSlot(
        val cardId: Int,
        val bgId: Int,
        val titleId: Int,
        val subId: Int
    )

    companion object {
        const val ACTION_REFRESH = "com.example.todolist.widget.REFRESH_TODAY"
    }
}
