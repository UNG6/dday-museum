package com.ung6.ddaymuseum.system

import android.app.PendingIntent
import android.app.WallpaperManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build

/** 폰 홈 화면·바탕화면에 바로 띄우기. */
object Phone {
    /** 이 D-day 위젯을 폰 홈 화면에 놓겠냐고 폰이 묻는 창을 띄운다. 안 되는 폰이면 false. */
    fun pinWidget(ctx: Context, ddayId: String): Boolean = runCatching {
        val m = AppWidgetManager.getInstance(ctx)
        if (!m.isRequestPinAppWidgetSupported) return false
        val back = PendingIntent.getBroadcast(
            ctx, ddayId.hashCode(),
            Intent(ctx, DDayWidget::class.java).setAction(DDayWidget.ACTION_PINNED).putExtra(DDayWidget.EXTRA_DDAY, ddayId),
            // 폰이 위젯 번호를 채워 넣어야 해서 바꿀 수 있게 둔다.
            PendingIntent.FLAG_UPDATE_CURRENT or if (Build.VERSION.SDK_INT >= 31) PendingIntent.FLAG_MUTABLE else 0,
        )
        m.requestPinAppWidget(ComponentName(ctx, DDayWidget::class.java), null, back)
    }.getOrDefault(false)

    /** 폰 설정의 이 앱 알림 화면을 연다(한 번 거절하면 앱 안에서는 다시 물을 수 없어서). */
    fun openNotifySettings(ctx: Context) {
        val i = Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, ctx.packageName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (!notifyBlocked(ctx)) return
        runCatching { ctx.startActivity(i) }
    }

    fun notifyBlocked(ctx: Context) = !androidx.core.app.NotificationManagerCompat.from(ctx).areNotificationsEnabled()

    /** 폰의 라이브 배경화면 미리보기·설정 화면을 연다. */
    fun openWallpaper(ctx: Context): Boolean {
        val i = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
            .putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, ComponentName(ctx, DDayWallpaper::class.java))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return runCatching { ctx.startActivity(i) }.isSuccess ||
            runCatching { ctx.startActivity(Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
    }
}
