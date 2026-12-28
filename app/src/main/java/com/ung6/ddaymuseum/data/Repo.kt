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
class Repo private constructor(private val context: Context) {
    companion object {
        @Volatile private var inst: Repo? = null
        /** 앱·위젯·알림이 같은 저장소 하나를 쓴다. */
        fun get(context: Context): Repo = inst ?: synchronized(this) {
            inst ?: Repo(context.applicationContext).also { inst = it }
        }
    }

    /** 데이터가 바뀔 때마다 부른다(위젯·알림·배경화면 다시 맞추기). */
    val listeners = java.util.concurrent.CopyOnWriteArrayList<(AppData) -> Unit>()

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true; prettyPrint = false }
    private val file = File(context.filesDir, "app.json")
    /** 바로 전 저장 상태. */
    private val prev = File(context.filesDir, "app.prev.json")
    /** 백업에서 되돌리기 직전 상태. */
    private val beforeRestore = File(context.filesDir, "app.before-restore.json")
    private val _data = MutableStateFlow(load())
    val data: StateFlow<AppData> = _data.asStateFlow()

    private fun load(): AppData {
        // 저장 파일이 깨졌으면 바로 전 상태를, 그것도 안 되면 빈 데이터를 쓴다.
        for (f in listOf(file, prev)) {
            if (!f.exists()) continue
            runCatching { return json.decodeFromString(AppData.serializer(), f.readText()) }
                .onFailure { runCatching { f.copyTo(File(context.filesDir, "app.broken.${System.currentTimeMillis()}.json"), overwrite = true) } }
        }
        return AppData()
    }

    @Synchronized
    fun update(change: (AppData) -> AppData) {
        val next = change(_data.value)
        _data.value = next
        val tmp = File(context.filesDir, "app.json.tmp")
        tmp.writeText(json.encodeToString(AppData.serializer(), next))
        if (file.exists()) file.renameTo(prev)
        tmp.renameTo(file)
        cleanUnusedFonts(next)
        listeners.forEach { runCatching { it(next) } }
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

    /** 안 쓰는 글씨체 파일을 지운다. (사진·영상은 갤러리에 남겨 두고, 갤러리에서 지운다.) */
    private fun cleanUnusedFonts(d: AppData) {
        // 되돌리기를 취소하면 옛 글씨체가 다시 필요하므로 그것도 쓰는 중으로 본다.
        val old = if (beforeRestore.exists()) runCatching { json.decodeFromString(AppData.serializer(), beforeRestore.readText()).customFonts }.getOrElse { return } else emptyList()
        val used = (d.customFonts + old).map { it.file }.toSet()
        File(context.filesDir, "fonts").listFiles()?.forEach { f ->
            // 방금 고른 파일(아직 저장 전)은 지우지 않게 10분 여유를 둔다.
            if (f.absolutePath !in used && System.currentTimeMillis() - f.lastModified() > 10 * 60 * 1000) f.delete()
        }
    }

    // ---------- 갤러리 ----------

    fun mediaDir() = File(context.filesDir, "media").apply { mkdirs() }

    fun mediaFiles(): List<File> = mediaDir().listFiles()?.filter { it.isFile }?.sortedByDescending { it.lastModified() } ?: emptyList()

    /** 파일을 쓰는 곳들(이름). 비어 있으면 안 쓰는 파일. */
    fun usage(path: String, d: AppData = data.value): List<String> = buildList {
        d.ddays.forEach { if (it.decor.bg.file == path) add("D-day '${it.name}' 배경") }
        if (d.calendar.bg.file == path) add("달력 배경")
        d.calendar.months.forEach { (k, v) -> if (v.file == path) add("달력 ${k.replace('-', '.')} 그림") }
        d.calendar.years.forEach { (k, v) -> if (v.file == path) add("${k}년 한 장 달력") }
        d.museum.forEach { if (it.file == path || it.thumb == path) add("박물관 '${it.title}'") }
    }

    fun deleteFiles(paths: Collection<String>) = withLock {
        val dir = mediaDir().canonicalPath
        paths.forEach { p -> File(p).takeIf { it.canonicalPath.startsWith(dir) }?.delete() }
    }

    private inline fun <T> withLock(block: () -> T): T = synchronized(this) { block() }

    /** 바이트를 갤러리에 파일로 저장(썸네일 등). */
    fun saveBytes(bytes: ByteArray, ext: String): String {
        val out = File(mediaDir(), "${UUID.randomUUID()}.$ext")
        out.writeBytes(bytes)
        return out.absolutePath
    }

    fun typeOf(f: File): BgType = when (f.extension.lowercase()) {
        "gif" -> BgType.GIF
        "mp4", "webm", "mov", "3gpp", "mkv", "x-matroska" -> BgType.VIDEO
        else -> BgType.IMAGE
    }

    fun durationOf(f: File): Long = videoDuration(f)

    // ---------- 백업 ----------

    /** app.json + 사진·영상 + 글씨체를 zip 하나로. */
    suspend fun backup(uri: Uri) = withContext(Dispatchers.IO) {
        context.contentResolver.openOutputStream(uri)!!.use { os ->
            java.util.zip.ZipOutputStream(os.buffered()).use { zip ->
                zip.putNextEntry(java.util.zip.ZipEntry("app.json"))
                zip.write(json.encodeToString(AppData.serializer(), data.value).toByteArray())
                zip.closeEntry()
                listOf("media", "fonts").forEach { sub ->
                    File(context.filesDir, sub).listFiles()?.forEach { f ->
                        zip.putNextEntry(java.util.zip.ZipEntry("$sub/${f.name}"))
                        f.inputStream().use { it.copyTo(zip) }
                        zip.closeEntry()
                    }
                }
            }
        }
    }

    /** 백업 zip에서 되돌린다. 지금 데이터는 모두 바뀐다. */
    suspend fun restore(uri: Uri) = withContext(Dispatchers.IO) {
        var text: String? = null
        val root = context.filesDir.canonicalPath
        context.contentResolver.openInputStream(uri)!!.use { ins ->
            java.util.zip.ZipInputStream(ins.buffered()).use { zip ->
                while (true) {
                    val e = zip.nextEntry ?: break
                    val name = e.name
                    when {
                        name == "app.json" -> text = zip.readBytes().decodeToString()
                        (name.startsWith("media/") || name.startsWith("fonts/")) && !e.isDirectory -> {
                            val out = File(context.filesDir, name)
                            // zip 안의 이상한 경로(../)는 무시
                            if (out.canonicalPath.startsWith(root)) {
                                out.parentFile?.mkdirs()
                                out.outputStream().use { zip.copyTo(it) }
                            }
                        }
                    }
                }
            }
        }
        val raw = text ?: error("백업 파일에 app.json이 없어요")
        // 다른 폰에서 만든 백업이면 파일 경로 앞부분이 다를 수 있어서 이 폰 경로로 바꾼다.
        val fixed = Regex("\"[^\"]*?/files/(media|fonts)/").replace(raw) { m -> "\"$root/${m.groupValues[1]}/" }
        val restored = json.decodeFromString(AppData.serializer(), fixed)
        beforeRestore.writeText(json.encodeToString(AppData.serializer(), data.value))
        // 위젯 연결은 이 폰의 것을 그대로 두고, 사용법은 다시 띄우지 않는다.
        update { now -> restored.copy(widgets = now.widgets, settings = restored.settings.copy(guideSeen = true)) }
    }

    fun canUndoRestore() = beforeRestore.exists()

    /** 되돌리기를 취소하고 그 직전 상태로. */
    fun undoRestore() {
        val before = json.decodeFromString(AppData.serializer(), beforeRestore.readText())
        update { now -> before.copy(widgets = now.widgets) }
        beforeRestore.delete()
    }
}

data class ImportedMedia(val path: String, val type: BgType, val durationMs: Long)
