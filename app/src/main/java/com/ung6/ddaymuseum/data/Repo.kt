package com.ung6.ddaymuseum.data

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

/**
 * 앱 데이터 저장소. filesDir/app.json 하나에 저장하고,
 * 배경·글씨체 파일은 filesDir/media, filesDir/fonts에 복사해 둔다(갤러리에서 지워도 남음).
 */
class Repo(private val context: Context) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; prettyPrint = false }
    private val file = File(context.filesDir, "app.json")
    private val _data = MutableStateFlow(load())
    val data: StateFlow<AppData> = _data.asStateFlow()

    private fun load(): AppData = try {
        if (file.exists()) json.decodeFromString(AppData.serializer(), file.readText()) else AppData()
    } catch (e: Exception) {
        // 읽기에 실패하면 원본을 남겨 두고 빈 데이터로 시작한다.
        file.copyTo(File(context.filesDir, "app.broken.${System.currentTimeMillis()}.json"), overwrite = true)
        AppData()
    }

    @Synchronized
    fun update(change: (AppData) -> AppData) {
        val next = change(_data.value)
        _data.value = next
        val tmp = File(context.filesDir, "app.json.tmp")
        tmp.writeText(json.encodeToString(AppData.serializer(), next))
        tmp.renameTo(file)
        cleanUnusedMedia(next)
    }

    /** 고른 사진·GIF·영상을 앱 안으로 복사한다. */
    suspend fun importMedia(uri: Uri): ImportedMedia = withContext(Dispatchers.IO) {
        val cr = context.contentResolver
        val mime = cr.getType(uri) ?: ""
        val ext = when {
            mime == "image/gif" -> "gif"
            mime.startsWith("video/") -> mime.substringAfter('/').let { if (it == "quicktime") "mov" else it }
            mime == "image/png" -> "png"
            mime == "image/webp" -> "webp"
            else -> "jpg"
        }
        val dir = File(context.filesDir, "media").apply { mkdirs() }
        val out = File(dir, "${UUID.randomUUID()}.$ext")
        cr.openInputStream(uri)!!.use { input -> out.outputStream().use { input.copyTo(it) } }
        val type = when {
            mime == "image/gif" -> BgType.GIF
            mime.startsWith("video/") -> BgType.VIDEO
            else -> BgType.IMAGE
        }
        val duration = if (type == BgType.VIDEO) videoDuration(out) else 0L
        ImportedMedia(out.absolutePath, type, duration)
    }

    /** 내 글씨체(TTF·OTF)를 앱 안으로 복사한다. */
    suspend fun importFont(uri: Uri): CustomFont = withContext(Dispatchers.IO) {
        val cr = context.contentResolver
        var name = "내 글씨체"
        cr.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) name = c.getString(0).substringBeforeLast('.')
        }
        val id = UUID.randomUUID().toString().take(8)
        val dir = File(context.filesDir, "fonts").apply { mkdirs() }
        val out = File(dir, "$id.ttf")
        cr.openInputStream(uri)!!.use { input -> out.outputStream().use { input.copyTo(it) } }
        CustomFont(id = id, name = name, file = out.absolutePath)
    }

    private fun videoDuration(f: File): Long = try {
        MediaMetadataRetriever().run {
            setDataSource(f.absolutePath)
            val d = extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            release()
            d
        }
    } catch (e: Exception) {
        0L
    }

    /** 어디에도 안 쓰이는 배경·글씨체 파일을 지운다. */
    private fun cleanUnusedMedia(d: AppData) {
        val used = buildSet {
            d.ddays.forEach { it.decor.bg.file?.let(::add) }
            d.customFonts.forEach { add(it.file) }
        }
        listOf("media", "fonts").forEach { sub ->
            File(context.filesDir, sub).listFiles()?.forEach { f ->
                // 방금 고른 파일(아직 저장 전)은 지우지 않게 10분 여유를 둔다.
                if (f.absolutePath !in used && System.currentTimeMillis() - f.lastModified() > 10 * 60 * 1000) f.delete()
            }
        }
    }
}

data class ImportedMedia(val path: String, val type: BgType, val durationMs: Long)
