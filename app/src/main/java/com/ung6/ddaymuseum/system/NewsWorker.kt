package com.ung6.ddaymuseum.system

import android.content.Context
import android.content.Intent
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.ung6.ddaymuseum.MainActivity
import com.ung6.ddaymuseum.data.ChannelKind
import com.ung6.ddaymuseum.data.NewsItem
import com.ung6.ddaymuseum.data.Repo
import com.ung6.ddaymuseum.logic.Net
import java.util.concurrent.TimeUnit

/** 유튜브 채널 새 영상 가져오기(RSS). X·인스타는 글을 가져오지 않고 바로가기만 둔다. */
object News {
    /** 새로 들어온 영상 수를 돌려준다. */
    suspend fun refresh(ctx: Context, notify: Boolean): Int {
        val repo = Repo.get(ctx)
        val data = repo.data.value
        val yt = data.channels.filter { it.kind == ChannelKind.YOUTUBE && it.channelId.isNotEmpty() }
        if (yt.isEmpty()) return 0
        val known = data.news.map { it.videoId }.toSet()
        val fresh = mutableListOf<NewsItem>()
        val toNotify = mutableListOf<NewsItem>()
        var failed = 0
        yt.forEach { ch ->
            val got = runCatching { Net.channelVideos(ch.channelId, ch.name) }.getOrNull()
            if (got == null) { failed++; return@forEach }
            val list = got
                .filter { ch.shorts || !it.shorts }
            val firstTime = data.news.none { it.channelId == ch.channelId }
            list.filter { it.videoId !in known }.forEach { item ->
                // 채널을 처음 추가했을 때 받은 옛 영상은 '본 것'으로 둔다(알림 폭탄 방지).
                val n = if (firstTime) item.copy(seen = item.published < System.currentTimeMillis() - 3 * 86_400_000L) else item
                fresh += n
                if (!firstTime && ch.notify) toNotify += n
            }
        }
        if (fresh.isNotEmpty()) {
            repo.update { a -> a.copy(news = (a.news + fresh).distinctBy { it.videoId }.sortedByDescending { it.published }.take(200)) }
        }
        if (notify && data.settings.notify) toNotify.take(5).forEach { n ->
            val open = Intent(ctx, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra(MainActivity.EXTRA_ROUTE, "news")
            }
            Alarms.notify(ctx, n.videoId.hashCode(), Alarms.CH_NEWS, "${n.channelName} 새 ${if (n.shorts) "쇼츠" else "영상"}", n.title, open)
        }
        // 하나도 못 가져왔으면 -1: '새 영상 없음'과 구별한다.
        return if (failed == yt.size) -1 else fresh.size
    }
}

class NewsWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        Alarms.channels(applicationContext)
        News.refresh(applicationContext, notify = true)
        return Result.success()
    }

    companion object {
        /** 채널이 있으면 몇 시간마다 확인하도록 예약한다. */
        fun plan(ctx: Context) {
            val data = Repo.get(ctx).data.value
            val wm = WorkManager.getInstance(ctx)
            if (data.channels.none { it.kind == ChannelKind.YOUTUBE }) {
                wm.cancelUniqueWork("news")
                return
            }
            val req = PeriodicWorkRequestBuilder<NewsWorker>(data.settings.newsEveryHours.coerceIn(1, 24).toLong(), TimeUnit.HOURS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
            wm.enqueueUniquePeriodicWork("news", ExistingPeriodicWorkPolicy.UPDATE, req)
        }
    }
}
