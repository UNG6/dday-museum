package com.ung6.ddaymuseum.system

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.RemoteViews
import com.ung6.ddaymuseum.MainActivity
import com.ung6.ddaymuseum.R
import com.ung6.ddaymuseum.data.AppData
import com.ung6.ddaymuseum.data.Repo
import kotlin.math.max
import kotlin.math.min

/**
 * 홈 화면 D-day 위젯. 크기를 바꾸면 그 크기에 맞춰 다시 그린다.
 * 배경·글씨체·색은 꾸미기 그대로, 모션·영상 움직임은 없다(첫 장면).
 */
class DDayWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = later {
        val data = Repo.get(context).data.value
        ids.forEach { draw(context, manager, it, data) }
        Alarms.schedule(context)
    }

    /** 앱의 '위젯 놓기' 버튼으로 놓인 위젯: 그 D-day를 이어 준다. */
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_PINNED) { super.onReceive(context, intent); return }
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val dday = intent.getStringExtra(EXTRA_DDAY) ?: return
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) return
        val repo = Repo.get(context)
        repo.update { a -> a.copy(widgets = a.widgets + (id.toString() to dday)) }
        later {
            draw(context, AppWidgetManager.getInstance(context), id, repo.data.value)
            Alarms.schedule(context)
        }
    }

    /** 그림 그리기는 뒤에서 한다(화면이 멈칫하지 않게). */
    private fun later(block: () -> Unit) {
        val done = goAsync()
        Thread { try { runCatching(block) } finally { done?.finish() } }.start()
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, newOptions: Bundle) = later {
        draw(context, manager, id, Repo.get(context).data.value)
    }

    override fun onDeleted(context: Context, ids: IntArray) {
        Repo.get(context).update { a -> a.copy(widgets = a.widgets - ids.map { it.toString() }.toSet()) }
    }

    companion object {
        const val ACTION_PINNED = "com.ung6.ddaymuseum.PINNED"
        const val EXTRA_DDAY = "dday"
        fun count(context: Context) = AppWidgetManager.getInstance(context).getAppWidgetIds(ComponentName(context, DDayWidget::class.java)).size

        fun updateAll(context: Context, data: AppData = Repo.get(context).data.value) {
            val m = AppWidgetManager.getInstance(context)
            m.getAppWidgetIds(ComponentName(context, DDayWidget::class.java)).forEach { draw(context, m, it, data) }
        }

        fun draw(context: Context, m: AppWidgetManager, id: Int, data: AppData) {
            val opts = m.getAppWidgetOptions(id)
            val portrait = context.resources.configuration.orientation != android.content.res.Configuration.ORIENTATION_LANDSCAPE
            val wDp = (if (portrait) opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH) else opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH)).takeIf { it > 0 } ?: 250
            val hDp = (if (portrait) opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT) else opts.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)).takeIf { it > 0 } ?: 110
            val density = context.resources.displayMetrics.density
            // 위젯 그림은 크기 제한이 있어서 너무 크면 줄여 그린다.
            val k = min(density, 900f / max(wDp, hDp))
            val d = Render.pick(data, data.widgets[id.toString()])
            val bmp = Render.widgetBitmap(context, data, d, (wDp * k).toInt(), (hDp * k).toInt(), k)
            val views = RemoteViews(context.packageName, R.layout.widget_dday)
            views.setImageViewBitmap(R.id.widget_image, bmp)
            views.setContentDescription(R.id.widget_image, d?.let { "${it.name} D-day" } ?: "D-day")
            val open = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                d?.let { putExtra(MainActivity.EXTRA_DDAY, it.id) }
            }
            views.setOnClickPendingIntent(
                R.id.widget_image,
                PendingIntent.getActivity(context, id, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE),
            )
            m.updateAppWidget(id, views)
        }
    }
}
