package com.ung6.ddaymuseum.ui

import android.graphics.BitmapFactory
import android.media.ExifInterface
import android.media.MediaMetadataRetriever
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.ung6.ddaymuseum.data.Background
import com.ung6.ddaymuseum.data.BgType
import com.ung6.ddaymuseum.logic.Place
import com.ung6.ddaymuseum.system.Render
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.concurrent.ConcurrentHashMap

// ---------- 오늘 날짜 ----------

/** 오늘. 앱을 다시 열거나 자정이 지나면 저절로 바뀐다. */
@Composable
fun rememberToday(): LocalDate {
    var today by remember { mutableStateOf(LocalDate.now()) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                today = LocalDate.now()
                val next = Duration.between(LocalDateTime.now(), LocalDate.now().plusDays(1).atStartOfDay()).toMillis()
                delay(next.coerceIn(1_000, 60 * 60_000L) + 300)
            }
        }
    }
    return today
}

/** 폰에서 이 앱 알림이 막혀 있는지. 폰 설정에 다녀오면 다시 확인한다. */
@Composable
fun rememberNotifyBlocked(): Boolean {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    var blocked by remember { mutableStateOf(com.ung6.ddaymuseum.system.Phone.notifyBlocked(ctx)) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(owner) { owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) { blocked = com.ung6.ddaymuseum.system.Phone.notifyBlocked(ctx) } }
    return blocked
}

// ---------- 나가기 전에 묻기 ----------

/** 바꾼 게 있으면 나가기 전에 저장할지 묻는다. 돌려주는 함수를 '뒤로' 버튼에 건다. */
@Composable
fun rememberLeave(changed: Boolean, onSave: (() -> Unit)?, onLeave: () -> Unit): () -> Unit {
    var ask by remember { mutableStateOf(false) }
    BackHandler(enabled = changed) { ask = true }
    if (ask) {
        AlertDialog(
            onDismissRequest = { ask = false },
            title = { Text("저장하지 않고 나갈까요?", fontSize = Size.body18) },
            text = { Text("이번에 쓰거나 바꾼 내용이 없어져요.", fontSize = Size.sub) },
            confirmButton = {
                Column {
                    if (onSave != null) TextButton({ ask = false; onSave() }) { Text("저장하고 나가기", fontSize = Size.body) }
                    TextButton({ ask = false }) { Text("계속 쓰기", fontSize = Size.body) }
                    TextButton({ ask = false; onLeave() }) { Text("그냥 나가기", color = Ink.danger, fontSize = Size.body) }
                }
            },
        )
    }
    return { if (changed) ask = true else onLeave() }
}

/** 지우기 전에 한 번 묻는 창. */
@Composable
fun ConfirmDialog(title: String, text: String, yes: String, onDismiss: () -> Unit, onYes: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontSize = Size.body18) },
        text = { Text(text, fontSize = Size.sub) },
        confirmButton = { TextButton({ onDismiss(); onYes() }) { Text(yes, color = Ink.danger, fontSize = Size.body) } },
        dismissButton = { TextButton(onDismiss) { Text("취소", fontSize = Size.body) } },
    )
}

// ---------- 그림·영상 크기 ----------

/** 그림·영상의 보이는 가로·세로(돌려 찍은 사진은 바로 세운 크기). */
object MediaInfo {
    private val cache = ConcurrentHashMap<String, Pair<Int, Int>>()
    private val videoExt = setOf("mp4", "webm", "mov", "3gpp", "mkv", "x-matroska")

    fun isVideo(path: String) = File(path).extension.lowercase() in videoExt

    fun cached(path: String?): Pair<Int, Int>? = path?.let { cache[it] }

    fun size(path: String?): Pair<Int, Int>? {
        if (path == null || !File(path).exists()) return null
        cache[path]?.let { return it }
        val s = runCatching { if (isVideo(path)) video(path) else image(path) }.getOrNull()
        if (s != null) cache[path] = s
        return s
    }

    private fun image(path: String): Pair<Int, Int>? {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, o)
        if (o.outWidth <= 0 || o.outHeight <= 0) return null
        val turned = runCatching {
            ExifInterface(path).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1) in 5..8
        }.getOrDefault(false)
        return if (turned) o.outHeight to o.outWidth else o.outWidth to o.outHeight
    }

    private fun video(path: String): Pair<Int, Int>? {
        val r = MediaMetadataRetriever()
        try {
            r.setDataSource(path)
            val w = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: return null
            val h = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: return null
            val rot = r.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            return if (rot == 90 || rot == 270) h to w else w to h
        } finally {
            r.release()
        }
    }
}

/** 화면에서 쓰는 크기. 영상은 뒤에서 읽어 온다. */
@Composable
fun rememberMediaSize(path: String?): Pair<Int, Int>? {
    if (path == null) return null
    if (!MediaInfo.isVideo(path)) return remember(path) { MediaInfo.size(path) }
    val s by produceState(MediaInfo.cached(path), path) { value = withContext(Dispatchers.IO) { MediaInfo.size(path) } }
    return s
}

// ---------- 밝은 배경에서도 읽히게 ----------

/** 칸 바탕의 가장 옅은 정도. 배경이 밝으면 올라가서 흰 글씨가 읽힌다. */
val LocalPanelFloor = compositionLocalOf { 0f }

object BgLuma {
    private val cache = ConcurrentHashMap<String, Float>()
    fun key(bg: Background) = "${bg.type}|${bg.file}|${bg.color1}|${bg.color2}|${bg.trimStartMs}"
    fun cached(bg: Background): Float? = cache[key(bg)] ?: if (bg.type == BgType.IMAGE || bg.type == BgType.GIF || bg.type == BgType.VIDEO) null else of(bg)

    private fun luma(c: Int) = (0.2126f * (c shr 16 and 0xFF) + 0.7152f * (c shr 8 and 0xFF) + 0.0722f * (c and 0xFF)) / 255f

    /** 배경의 밝은 쪽 밝기(0~1). */
    fun of(bg: Background): Float = cache.getOrPut(key(bg)) {
        when (bg.type) {
            BgType.NONE -> 0f
            BgType.COLOR -> luma(Render.color(bg.color1))
            BgType.GRADIENT -> maxOf(luma(Render.color(bg.color1)), luma(Render.color(bg.color2)))
            else -> {
                val b = Render.loadFrame(bg, 48) ?: return@getOrPut 0f
                val px = IntArray(b.width * b.height)
                b.getPixels(px, 0, b.width, 0, 0, b.width, b.height)
                val l = FloatArray(px.size) { luma(px[it]) }
                l.sort()
                l[(l.size * 0.85f).toInt().coerceAtMost(l.lastIndex)]
            }
        }
    }
}

/** 이 배경 위에 놓일 칸이 얼마나 진해야 하는지. 밝은 종이 스타일은 원래 읽히므로 0. */
@Composable
fun rememberPanelFloor(bg: Background): Float {
    val l by produceState(BgLuma.cached(bg) ?: 0f, BgLuma.key(bg)) { value = withContext(Dispatchers.IO) { BgLuma.of(bg) } }
    if (!Ink.dark) return 0f
    return Place.panelFloor(l * (1f - bg.dim * Render.DIM))
}

// ---------- 홈 배치 기억 ----------

/** 홈에서 실제로 놓인 자리. 꾸미기 화면이 같은 자리에 글씨를 보여 주려고 읽는다. */
object HomeMetrics {
    var heroTop by mutableStateOf<Float?>(null)
    var cards by mutableStateOf<Map<Int, Rect>>(emptyMap())
}
