package com.ung6.ddaymuseum.system

import android.content.ContentValues
import android.content.Context
import android.os.Environment
import android.provider.MediaStore
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.ung6.ddaymuseum.data.AppData
import com.ung6.ddaymuseum.data.Repo
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/**
 * 일주일에 한 번 폰의 '다운로드/D-day 박물관' 폴더에 백업 zip을 남긴다(로그인 없음, 최근 2개만).
 * 앱을 지워도 이 파일은 남아서, 다시 설치한 뒤 설정에서 되돌릴 수 있다.
 */
object AutoBackup {
    private const val PREFS = "backup"
    private const val PREFIX = "dday-auto-"
    private const val FOLDER = "D-day 박물관"
    private const val WEEK = 7 * 24 * 60 * 60 * 1000L
    const val WHERE = "내 파일 → 다운로드 → D-day 박물관"

    data class Info(val at: Long, val error: String?)

    fun info(ctx: Context): Info {
        val p = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return Info(p.getLong("at", 0L), p.getString("error", null))
    }

    /** 하루에 한 번 깨어나서, 마지막 백업이 일주일 넘었으면 백업한다. */
    fun plan(ctx: Context) {
        val wm = WorkManager.getInstance(ctx)
        if (!Repo.get(ctx).data.value.settings.autoBackup) { wm.cancelUniqueWork("backup"); return }
        val req = PeriodicWorkRequestBuilder<BackupWorker>(24, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiresStorageNotLow(true).build())
            .build()
        wm.enqueueUniquePeriodicWork("backup", ExistingPeriodicWorkPolicy.KEEP, req)
    }

    /** 넣어 둔 게 하나도 없으면 백업하지 않는다(빈 백업이 좋은 백업을 밀어내지 않게). */
    fun worthSaving(d: AppData) = d.ddays.isNotEmpty() || d.events.isNotEmpty() || d.museum.isNotEmpty()

    fun due(last: Long, now: Long = System.currentTimeMillis()) = now - last >= WEEK || last > now

    suspend fun run(ctx: Context) {
        val repo = Repo.get(ctx)
        if (!worthSaving(repo.data.value) || !due(info(ctx).at)) return
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val cr = ctx.contentResolver
        val col = MediaStore.Downloads.EXTERNAL_CONTENT_URI
        val uri = runCatching {
            cr.insert(col, ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, "$PREFIX${LocalDate.now()}.zip")
                put(MediaStore.Downloads.MIME_TYPE, "application/zip")
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/$FOLDER")
                put(MediaStore.Downloads.IS_PENDING, 1)
            })
        }.getOrNull()
        if (uri == null) { prefs.edit().putString("error", "파일을 만들지 못했어요").apply(); return }
        runCatching {
            repo.backup(uri)
            cr.update(uri, ContentValues().apply { put(MediaStore.Downloads.IS_PENDING, 0) }, null, null)
        }.onSuccess {
            prefs.edit().putLong("at", System.currentTimeMillis()).remove("error").apply()
            // 새 백업이 끝난 뒤에만 오래된 것을 지운다.
            runCatching { trim(ctx) }
        }.onFailure { e ->
            runCatching { cr.delete(uri, null, null) }
            prefs.edit().putString("error", e.message ?: "알 수 없는 오류").apply()
        }
    }

    private fun trim(ctx: Context) {
        val cr = ctx.contentResolver
        val col = MediaStore.Downloads.EXTERNAL_CONTENT_URI
        val ids = mutableListOf<Long>()
        cr.query(col, arrayOf(MediaStore.Downloads._ID), "${MediaStore.Downloads.DISPLAY_NAME} LIKE ?", arrayOf("$PREFIX%"), "${MediaStore.Downloads.DATE_ADDED} DESC")?.use { c ->
            while (c.moveToNext()) ids += c.getLong(0)
        }
        ids.drop(2).forEach { cr.delete(android.content.ContentUris.withAppendedId(col, it), null, null) }
    }
}

class BackupWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        AutoBackup.run(applicationContext)
        return Result.success()
    }
}
