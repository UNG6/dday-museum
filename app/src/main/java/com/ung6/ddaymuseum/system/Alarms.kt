package com.ung6.ddaymuseum.system

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.ung6.ddaymuseum.MainActivity
import com.ung6.ddaymuseum.data.AppData
import com.ung6.ddaymuseum.data.Repo
import com.ung6.ddaymuseum.logic.CalLogic
import com.ung6.ddaymuseum.logic.DDayCalc
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.YearMonth
import java.time.ZoneId

/** 알릴 것 하나. */
data class Reminder(val at: Long, val key: String, val title: String, val text: String, val loud: Boolean, val ddayId: String?)

/**
 * 알림 예약. 다가오는 알림 중 가장 빠른 것 하나와 자정(위젯 날짜 바꾸기)만 예약해 두고,
 * 울리면 그때 다음 것을 다시 예약한다.
 */
object Alarms {
    const val CH_NORMAL = "dday"
    const val CH_LOUD = "dday_loud"
    const val CH_NEWS = "news"
    private const val ACTION_FIRE = "com.ung6.ddaymuseum.FIRE"
    private const val ACTION_MIDNIGHT = "com.ung6.ddaymuseum.MIDNIGHT"

    fun channels(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CH_NORMAL, "D-day 알림", NotificationManager.IMPORTANCE_DEFAULT))
        nm.createNotificationChannel(
            NotificationChannel(CH_LOUD, "D-day 알람(크게)", NotificationManager.IMPORTANCE_HIGH).apply {
                setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
                    AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(),
                )
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 600, 300, 600, 300, 600)
            },
        )
        nm.createNotificationChannel(NotificationChannel(CH_NEWS, "새 영상", NotificationManager.IMPORTANCE_DEFAULT))
    }

    private fun zone() = ZoneId.systemDefault()
    private fun ms(d: LocalDate, t: LocalTime) = LocalDateTime.of(d, t).atZone(zone()).toInstant().toEpochMilli()

    /** 지금 이후 알림 전부(가까운 순). */
    fun upcoming(data: AppData, now: Long = System.currentTimeMillis()): List<Reminder> {
        if (!data.settings.notify) return emptyList()
        val today = LocalDate.now()
        val out = mutableListOf<Reminder>()
        data.ddays.filter { it.alert.on }.forEach { d ->
            val time = runCatching { LocalTime.parse(d.alert.time) }.getOrDefault(LocalTime.of(9, 0))
            val t0 = DDayCalc.targetDate(d, today)
            val t1 = DDayCalc.targetDate(d, t0.plusDays(1))
            listOf(t0, t1).distinct().forEach { target ->
                d.alert.daysBefore.forEach { n ->
                    val at = ms(target.minusDays(n.toLong()), time)
                    if (at > now) {
                        val v = DDayCalc.view(d, target.minusDays(n.toLong()))
                        out += Reminder(at, "d:${d.id}:$target:$n", if (n == 0) "오늘은 ${d.name}" else "${d.name}까지 ${n}일", v.label + " · " + DDayCalc.dateText(target), d.alert.loud, d.id)
                    }
                }
            }
        }
        val ym = YearMonth.from(today)
        data.events.filter { it.remindMin != null }.forEach { e ->
            (0..2).flatMap { CalLogic.datesIn(e.date, e.repeat, ym.plusMonths(it.toLong())) }.forEach { day ->
                val t = e.time?.let { runCatching { LocalTime.parse(it) }.getOrNull() } ?: LocalTime.of(9, 0)
                val at = ms(day, t) - e.remindMin!! * 60_000L
                if (at > now) out += Reminder(at, "e:${e.id}:$day", e.name, (e.time ?: "하루 종일") + if (e.memo.isNotBlank()) " · ${e.memo}" else "", false, e.ddayId)
            }
        }
        return out.sortedBy { it.at }
    }

    private fun pi(ctx: Context, action: String, at: Long = 0L): PendingIntent =
        PendingIntent.getBroadcast(
            ctx, action.hashCode(),
            Intent(ctx, AlarmReceiver::class.java).setAction(action).putExtra("at", at),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

    /** 다음 알림 + 다음 자정을 예약한다. 데이터가 바뀔 때마다 부른다. */
    fun schedule(ctx: Context, data: AppData = Repo.get(ctx).data.value) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val next = upcoming(data).firstOrNull()
        val fire = pi(ctx, ACTION_FIRE, next?.at ?: 0L)
        am.cancel(fire)
        if (next != null) setExact(am, next.at, fire)
        val midnight = ms(LocalDate.now().plusDays(1), LocalTime.of(0, 0, 5))
        // 위젯이 있으면 자정에 꼭 맞춰 깨운다(안 그러면 몇 시간 늦을 수 있다).
        if (runCatching { DDayWidget.count(ctx) }.getOrDefault(0) > 0) setExact(am, midnight, pi(ctx, ACTION_MIDNIGHT))
        else am.set(AlarmManager.RTC, midnight, pi(ctx, ACTION_MIDNIGHT))
    }

    private fun setExact(am: AlarmManager, at: Long, p: PendingIntent) {
        val exact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()
        if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p)
        else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, p)
    }

    fun canNotify(ctx: Context) = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun notify(ctx: Context, id: Int, channel: String, title: String, text: String, open: Intent) {
        if (!canNotify(ctx)) return
        val p = PendingIntent.getActivity(ctx, id, open, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val n = NotificationCompat.Builder(ctx, channel)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle(title)
            .setContentText(text)
            .setAutoCancel(true)
            .setContentIntent(p)
            .setPriority(if (channel == CH_LOUD) NotificationCompat.PRIORITY_MAX else NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(if (channel == CH_LOUD) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_REMINDER)
            .build()
        try { NotificationManagerCompat.from(ctx).notify(id, n) } catch (_: SecurityException) {}
    }

    fun handle(ctx: Context, intent: Intent) {
        val repo = Repo.get(ctx)
        when (intent.action) {
            ACTION_FIRE -> {
                val at = intent.getLongExtra("at", 0L)
                // 예약한 시각 앞뒤 1분 안의 알림을 모두 띄운다.
                upcoming(repo.data.value, at - 60_000).filter { it.at <= at + 60_000 }.forEach { r ->
                    val open = Intent(ctx, MainActivity::class.java).apply {
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                        r.ddayId?.let { putExtra(MainActivity.EXTRA_DDAY, it) }
                    }
                    notify(ctx, r.key.hashCode(), if (r.loud) CH_LOUD else CH_NORMAL, r.title, r.text, open)
                }
                DDayWidget.updateAll(ctx)
            }
            ACTION_MIDNIGHT, Intent.ACTION_DATE_CHANGED, Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_TIME_CHANGED -> DDayWidget.updateAll(ctx)
        }
        schedule(ctx)
    }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Alarms.channels(context)
        val done = goAsync()
        Thread { try { runCatching { Alarms.handle(context, intent) } } finally { done.finish() } }.start()
    }
}

/** 폰을 다시 켜면 예약이 사라지므로 다시 건다. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Alarms.channels(context)
        val done = goAsync()
        Thread {
            try {
                runCatching { Alarms.schedule(context) }
                runCatching { DDayWidget.updateAll(context) }
                runCatching { NewsWorker.plan(context) }
                runCatching { AutoBackup.plan(context) }
            } finally { done.finish() }
        }.start()
    }
}
