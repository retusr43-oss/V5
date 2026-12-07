package io.github.retusr43oss.widgets.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import io.github.retusr43oss.widgets.R
import io.github.retusr43oss.widgets.data.ScheduleDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate

abstract class ScheduleWidgetProvider : AppWidgetProvider() {
    protected abstract val layoutId: Int
    protected abstract val widgetKind: WidgetKind

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        appWidgetIds.forEach { widgetId ->
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                val views = runCatching { render(context, widgetId) }.getOrElse { errorViews(context) }
                manager.updateAppWidget(widgetId, views)
            }
        }
    }

    private suspend fun render(context: Context, widgetId: Int): RemoteViews {
        val views = RemoteViews(context.packageName, layoutId)
        val openApp = PendingIntent.getActivity(
            context,
            widgetId,
            Intent(context, io.github.retusr43oss.widgets.MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        views.setOnClickPendingIntent(R.id.widget_root, openApp)
        val dao = ScheduleDatabase.get(context).lessonDao()
        val today = LocalDate.now().dayOfWeek.value
        when (widgetKind) {
            WidgetKind.COMPACT -> {
                val next = dao.getDay(today).firstOrNull { it.endMinute >= nowMinute() }
                views.setTextViewText(R.id.widget_title, next?.title ?: context.getString(R.string.widget_no_lessons))
                views.setTextViewText(R.id.widget_detail, next?.let { "${clock(it.startMinute)}–${clock(it.endMinute)}${if (it.room.isBlank()) "" else " · ${it.room}"}" } ?: "")
            }
            WidgetKind.MINIMAL -> {
                val next = dao.getDay(today).firstOrNull { it.endMinute >= nowMinute() }
                views.setTextViewText(R.id.widget_title, next?.let { "${clock(it.startMinute)}  ${it.title}" } ?: context.getString(R.string.widget_no_lessons))
            }
            WidgetKind.DAY -> {
                val lessons = dao.getDay(today)
                val text = if (lessons.isEmpty()) context.getString(R.string.widget_no_lessons) else lessons.joinToString("\n") { "${clock(it.startMinute)}–${clock(it.endMinute)}  ${it.title}${if (it.room.isBlank()) "" else " · ${it.room}"}" }
                views.setTextViewText(R.id.widget_content, text)
            }
            WidgetKind.WEEK -> {
                val days = context.resources.getStringArray(R.array.week_days)
                val lines = mutableListOf<String>()
                for (dayIndex in 1..7) {
                    val items = dao.getDay(dayIndex)
                    val summary = items.takeIf { it.isNotEmpty() }?.joinToString(", ") { "${clock(it.startMinute)} ${it.title}" } ?: context.getString(R.string.widget_empty)
                    lines += "${days[dayIndex - 1]}  $summary"
                }
                views.setTextViewText(R.id.widget_content, lines.joinToString("\n"))
            }
        }
        views.setTextViewText(R.id.widget_day, context.resources.getStringArray(R.array.week_days)[today - 1])
        return views
    }

    private fun errorViews(context: Context) = RemoteViews(context.packageName, layoutId).apply {
        val target = if (widgetKind == WidgetKind.DAY || widgetKind == WidgetKind.WEEK) R.id.widget_content else R.id.widget_title
        setTextViewText(target, context.getString(R.string.widget_unavailable))
    }

    private fun nowMinute(): Int = java.time.LocalTime.now().hour * 60 + java.time.LocalTime.now().minute
    private fun clock(minutes: Int): String = "%02d:%02d".format(minutes / 60, minutes % 60)
}

enum class WidgetKind { COMPACT, DAY, MINIMAL, WEEK }

class CompactScheduleWidget : ScheduleWidgetProvider() {
    override val layoutId = R.layout.widget_compact
    override val widgetKind = WidgetKind.COMPACT
}
class DayScheduleWidget : ScheduleWidgetProvider() {
    override val layoutId = R.layout.widget_day
    override val widgetKind = WidgetKind.DAY
}
class MinimalScheduleWidget : ScheduleWidgetProvider() {
    override val layoutId = R.layout.widget_minimal
    override val widgetKind = WidgetKind.MINIMAL
}
class WeekScheduleWidget : ScheduleWidgetProvider() {
    override val layoutId = R.layout.widget_week
    override val widgetKind = WidgetKind.WEEK
}

object WidgetRefresh {
    fun refresh(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val providers = listOf(CompactScheduleWidget::class.java, DayScheduleWidget::class.java, MinimalScheduleWidget::class.java, WeekScheduleWidget::class.java)
        providers.forEach { provider ->
            val ids = manager.getAppWidgetIds(ComponentName(context, provider))
            if (ids.isNotEmpty()) {
                context.sendBroadcast(Intent(context, provider).apply {
                    action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                    putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
                })
            }
        }
    }
}
