package com.ung6.ddaymuseum.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ung6.ddaymuseum.data.AppData
import com.ung6.ddaymuseum.data.BgType
import com.ung6.ddaymuseum.data.ImportedMedia
import com.ung6.ddaymuseum.data.MuseumItem
import com.ung6.ddaymuseum.data.MuseumKind
import com.ung6.ddaymuseum.logic.Net
import com.ung6.ddaymuseum.ui.Chip
import com.ung6.ddaymuseum.ui.ChipRow
import com.ung6.ddaymuseum.ui.Hint
import com.ung6.ddaymuseum.ui.Icon
import com.ung6.ddaymuseum.ui.IconButton
import com.ung6.ddaymuseum.ui.Ink
import com.ung6.ddaymuseum.ui.Input
import com.ung6.ddaymuseum.ui.LayoutSpec
import com.ung6.ddaymuseum.ui.LineIcon
import com.ung6.ddaymuseum.ui.Panel
import com.ung6.ddaymuseum.ui.Pill
import com.ung6.ddaymuseum.ui.SectionLabel
import com.ung6.ddaymuseum.ui.Segmented
import com.ung6.ddaymuseum.ui.SettingRow
import com.ung6.ddaymuseum.ui.Size
import com.ung6.ddaymuseum.ui.Thumb
import com.ung6.ddaymuseum.ui.TopBar
import com.ung6.ddaymuseum.ui.VGap
import com.ung6.ddaymuseum.ui.VideoPlayer
import com.ung6.ddaymuseum.ui.YouTubePlayer
import com.ung6.ddaymuseum.ui.YtControl
import kotlinx.coroutines.launch
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.util.UUID

private enum class MFilter(val label: String) { ALL("전체"), CLIP("클립"), MEDIA("사진·영상"), LINK("링크") }

private fun MuseumItem.isClip() = kind == MuseumKind.YOUTUBE
private fun MuseumItem.isMedia() = kind == MuseumKind.PHOTO || kind == MuseumKind.VIDEO || kind == MuseumKind.GIF
private fun MuseumItem.isLink() = kind == MuseumKind.X || kind == MuseumKind.INSTAGRAM || kind == MuseumKind.LINK

fun kindBadge(i: MuseumItem) = when (i.kind) {
    MuseumKind.YOUTUBE -> if (i.shorts) "YT 쇼츠" else "YT"
    MuseumKind.PHOTO -> "사진"
    MuseumKind.VIDEO -> "영상"
    MuseumKind.GIF -> "GIF"
    MuseumKind.X -> "X"
    MuseumKind.INSTAGRAM -> "인스타"
    MuseumKind.LINK -> "링크"
}

private fun badgeColor(k: MuseumKind) = when (k) {
    MuseumKind.YOUTUBE -> Color(0xFFE53935)
    MuseumKind.PHOTO -> Color(0xFFFF8FB1)
    MuseumKind.VIDEO -> Color(0xFF8FD3FF)
    MuseumKind.GIF -> Color(0xFFFFE36E)
    MuseumKind.X -> Color(0xFF111111)
    MuseumKind.INSTAGRAM -> Color(0xFFC13584)
    MuseumKind.LINK -> Color(0xFF666666)
}

fun sizeText(bytes: Long): String = when {
    bytes >= 1L shl 30 -> "%.1fGB".format(bytes / (1L shl 30).toFloat())
    bytes >= 1L shl 20 -> "%.1fMB".format(bytes / (1L shl 20).toFloat())
    bytes >= 1L shl 10 -> "${bytes shr 10}KB"
    else -> "${bytes}B"
}

private fun dayText(ms: Long): String {
    val d = Instant.ofEpochMilli(ms).atZone(ZoneId.systemDefault()).toLocalDate()
    return "${d.monthValue}.${d.dayOfMonth}"
}

private fun rangeText(i: MuseumItem): String? = when {
    i.kind != MuseumKind.YOUTUBE -> null
    i.endSec > 0 -> "${Net.mmss(i.startSec)}–${Net.mmss(i.endSec)}"
    i.startSec > 0 -> "${Net.mmss(i.startSec)}~"
    else -> null
}

fun openLink(ctx: Context, url: String) {
    runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}

@Composable
fun KindBadge(i: MuseumItem) {
    Text(
        kindBadge(i), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = if (i.kind == MuseumKind.GIF || i.kind == MuseumKind.VIDEO || i.kind == MuseumKind.PHOTO) Color(0xFF111111) else Color.White,
        modifier = Modifier.clip(RoundedCornerShape(4.dp)).background(badgeColor(i.kind)).padding(horizontal = 5.dp, vertical = 1.dp),
    )
}

fun thumbOf(i: MuseumItem): String? = i.thumb ?: when (i.kind) {
    MuseumKind.YOUTUBE -> Net.thumbUrl(i.videoId)
    MuseumKind.PHOTO, MuseumKind.GIF, MuseumKind.VIDEO -> i.file
    else -> null
}

/** 박물관에서 지금 보이는 순서(필터·정렬 적용). 크게 보기의 이전·다음도 이 순서를 따른다. */
fun museumOrder(data: AppData, filter: String, category: String?): List<MuseumItem> {
    val f = MFilter.entries.find { it.name == filter } ?: MFilter.ALL
    val list = data.museum.filter {
        when (f) { MFilter.ALL -> true; MFilter.CLIP -> it.isClip(); MFilter.MEDIA -> it.isMedia(); MFilter.LINK -> it.isLink() }
    }.filter { category == null || it.category == category }
    return when (data.settings.museumSort) {
        "new" -> list.sortedByDescending { it.createdAt }
        "old" -> list.sortedBy { it.createdAt }
        "name" -> list.sortedBy { it.title }
        else -> list
    }
}

private fun sortName(s: String) = when (s) { "new" -> "최신순"; "old" -> "오래된 순"; "name" -> "이름순"; else -> "내 순서" }

// ======================= 박물관 목록 =======================

@Composable
fun MuseumScreen(
    data: AppData,
    layout: LayoutSpec,
    onHome: () -> Unit,
    onAdd: () -> Unit,
    onNews: () -> Unit,
    onOpen: (id: String, filter: String, category: String?) -> Unit,
    onMove: (String, String) -> Unit,
    onSort: (String) -> Unit,
) {
    var filter by rememberSaveable { mutableStateOf(MFilter.ALL.name) }
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    var sortOpen by remember { mutableStateOf(false) }
    val items = museumOrder(data, filter, category)
    val newCount = data.news.count { !it.seen }
    val ml = layout.screen("mus", "ml")
    val ctx = LocalContext.current
    val sizes = remember(data.museum) { data.museum.associate { it.id to (it.file?.let { f -> File(f).length() } ?: 0L) } }

    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 16.dp)) {
        TopBar("클립 박물관", onHome = onHome) { IconButton(Icon.PLUS, "박물관에 추가", onAdd) }
        ChipRow {
            Chip("새 소식${if (newCount > 0) " $newCount" else ""}", false, onNews, outlined = true)
            MFilter.entries.forEach { f ->
                val n = museumOrder(data, f.name, null).size
                Chip("${f.label} $n", filter == f.name && category == null, { filter = f.name; category = null })
            }
            data.categories.filter { c -> data.museum.any { it.category == c } }.forEach { c ->
                Chip(c, category == c, { category = if (category == c) null else c })
            }
            Box {
                Chip(sortName(data.settings.museumSort) + " ▾", false, { sortOpen = true }, outlined = true)
                DropdownMenu(sortOpen, { sortOpen = false }) {
                    listOf("manual", "new", "old", "name").forEach { s ->
                        DropdownMenuItem(text = { Text(sortName(s), fontSize = Size.body) }, onClick = { onSort(s); sortOpen = false })
                    }
                }
            }
        }
        VGap(8.dp)
        if (items.isEmpty()) {
            Panel(pa = ml.pa, radius = ml.r.dp, modifier = Modifier.fillMaxWidth()) {
                Text(if (data.museum.isEmpty()) "아직 전시물이 없어요" else "여기에 맞는 전시물이 없어요", fontSize = Size.body18, fontWeight = FontWeight.Bold)
                Hint("유튜브 영상의 좋아하는 구간, 사진·영상·GIF, X·인스타 게시물 링크를 모아 둘 수 있어요.")
                Pill("+ 추가하기", onAdd, primary = true)
            }
            return@Column
        }
        ReorderableList(
            items = items,
            canReorder = data.settings.museumSort == "manual" && filter == MFilter.ALL.name && category == null,
            onMove = onMove,
            key = { it.id },
        ) { item, handle ->
            Panel(pa = ml.pa, radius = ml.r.dp, padding = 0.dp, modifier = Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 76.dp).clickable { onOpen(item.id, filter, category) }.padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (data.settings.museumSort == "manual" && filter == MFilter.ALL.name && category == null) {
                        Box(handle.size(32.dp, 48.dp), contentAlignment = Alignment.Center) { LineIcon(Icon.HANDLE, Ink.faint, 20.dp) }
                    }
                    Box(Modifier.width(104.dp).aspectRatio(16f / 10f).clip(RoundedCornerShape(8.dp))) {
                        Thumb(thumbOf(item), item.title, Modifier.fillMaxSize())
                        Box(Modifier.padding(4.dp).align(Alignment.TopStart)) { KindBadge(item) }
                        val corner = rangeText(item) ?: if (item.isLink()) "링크" else sizes[item.id]?.takeIf { it > 0 }?.let(::sizeText)
                        corner?.let {
                            Text(it, fontSize = 11.sp, color = Color.White, modifier = Modifier.align(Alignment.BottomEnd).padding(3.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xB3000000)).padding(horizontal = 4.dp))
                        }
                    }
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(item.title, fontSize = Size.body, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text("${item.category} · ${dayText(item.createdAt)} 추가", fontSize = Size.sub, color = Ink.sub, maxLines = 1)
                    }
                }
            }
        }
    }
}

// ======================= 크게 보기 =======================

@Composable
fun MuseumViewScreen(
    data: AppData,
    order: List<MuseumItem>,
    startId: String,
    onBack: () -> Unit,
    onSave: (MuseumItem) -> Unit,
    onRemove: (String) -> Unit,
) {
    var id by rememberSaveable { mutableStateOf(startId) }
    val idx = order.indexOfFirst { it.id == id }.coerceAtLeast(0)
    val item = order.getOrNull(idx) ?: run { LaunchedEffect(Unit) { onBack() }; return }
    val ctx = LocalContext.current
    var muted by rememberSaveable { mutableStateOf(false) }
    var rename by remember { mutableStateOf(false) }
    var confirm by remember { mutableStateOf(false) }
    var catOpen by remember { mutableStateOf(false) }
    val control = remember(item.id) { YtControl() }

    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 12.dp)) {
        TopBar("${idx + 1} / ${order.size}", onBack = onBack)
        Column(Modifier.verticalScroll(rememberScrollState())) {
            when (item.kind) {
                MuseumKind.YOUTUBE -> {
                    Box(Modifier.fillMaxWidth().aspectRatio(if (item.shorts) 9f / 12f else 16f / 9f).clip(RoundedCornerShape(10.dp)).background(Color.Black)) {
                        YouTubePlayer(item.videoId, item.startSec, item.endSec, muted, control, Modifier.fillMaxSize())
                    }
                    control.error?.let { Hint(it) }
                    VGap(8.dp)
                    Panel(modifier = Modifier.fillMaxWidth()) {
                        val end = if (item.endSec > 0) item.endSec else control.duration
                        Text(
                            (if (item.endSec > 0 || item.startSec > 0) "${Net.mmss(item.startSec)} – ${Net.mmss(end)} 구간만 재생" else "처음부터 끝까지") +
                                "   ${Net.mmss((control.current - item.startSec).coerceAtLeast(0f))} / ${Net.mmss((end - item.startSec).coerceAtLeast(0f))}",
                            fontSize = Size.sub, color = Ink.sub,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Pill("다시 재생", { control.replay() })
                            Pill(if (muted) "소리 켬" else "소리 끔", { muted = !muted })
                            Pill("YT 앱으로", { openLink(ctx, "https://www.youtube.com/watch?v=${item.videoId}&t=${item.startSec.toInt()}s") })
                        }
                    }
                }
                MuseumKind.PHOTO, MuseumKind.GIF -> ZoomImage(item.file, item.title)
                MuseumKind.VIDEO -> {
                    if (item.file != null && File(item.file).exists()) {
                        Box(Modifier.fillMaxWidth().aspectRatio(9f / 12f).clip(RoundedCornerShape(10.dp)).background(Color.Black)) {
                            VideoPlayer(item.file, muted, Modifier.fillMaxSize())
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { Pill(if (muted) "소리 켬" else "소리 끔", { muted = !muted }) }
                    } else Hint("파일이 없어요(갤러리에서 지웠을 수 있어요).")
                }
                MuseumKind.X, MuseumKind.INSTAGRAM, MuseumKind.LINK -> {
                    Panel(modifier = Modifier.fillMaxWidth()) {
                        Box(Modifier.fillMaxWidth().aspectRatio(16f / 10f).clip(RoundedCornerShape(8.dp))) {
                            Thumb(item.thumb, item.title, Modifier.fillMaxSize())
                            Box(Modifier.padding(6.dp)) { KindBadge(item) }
                        }
                        VGap(8.dp)
                        Text(item.title, fontSize = Size.body18, fontWeight = FontWeight.Bold)
                        Hint(item.note.ifBlank { "게시물 글은 가져오지 않아요. 아래 버튼으로 앱에서 열어 보세요." })
                    }
                    VGap(8.dp)
                    val appName = when (item.kind) { MuseumKind.X -> "X 앱으로 열기"; MuseumKind.INSTAGRAM -> "인스타 앱으로 열기"; else -> "링크 열기" }
                    Pill(appName, { openLink(ctx, item.url) }, primary = true, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Pill("링크 복사", {
                            ctx.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("링크", item.url))
                        })
                    }
                }
            }
            VGap(10.dp)
            Panel(modifier = Modifier.fillMaxWidth()) {
                Text(item.title, fontSize = Size.body18, fontWeight = FontWeight.Bold)
                rangeText(item)?.let { Box(Modifier.padding(vertical = 4.dp)) { Text("유튜브 · $it", fontSize = Size.badge, color = Color.White, modifier = Modifier.clip(RoundedCornerShape(50)).background(badgeColor(MuseumKind.YOUTUBE)).padding(horizontal = 8.dp, vertical = 2.dp)) } }
                Box {
                    SettingRow("분류", item.category, { catOpen = true })
                    DropdownMenu(catOpen, { catOpen = false }) {
                        data.categories.forEach { c -> DropdownMenuItem(text = { Text(c, fontSize = Size.body) }, onClick = { onSave(item.copy(category = c)); catOpen = false }) }
                    }
                }
                SettingRow("박물관에 추가한 날", com.ung6.ddaymuseum.logic.DDayCalc.dateText(Instant.ofEpochMilli(item.createdAt).atZone(ZoneId.systemDefault()).toLocalDate()))
                SettingRow("원본", when (item.kind) {
                    MuseumKind.YOUTUBE -> "유튜브 링크"; MuseumKind.X -> "X 링크"; MuseumKind.INSTAGRAM -> "인스타 링크"; MuseumKind.LINK -> "링크"
                    else -> item.file?.let { sizeText(File(it).length()) } ?: "-"
                }, if (item.url.isNotBlank()) ({ openLink(ctx, item.url) }) else null)
            }
            VGap(10.dp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Pill("‹ 이전", { if (idx > 0) id = order[idx - 1].id }, modifier = Modifier.weight(1f))
                Pill("다음 ›", { if (idx < order.lastIndex) id = order[idx + 1].id }, modifier = Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Pill("이름 고치기", { rename = true }, modifier = Modifier.weight(1f))
                Pill("빼기", { confirm = true }, danger = true, modifier = Modifier.weight(1f))
            }
            VGap(24.dp)
        }
    }
    if (rename) {
        var t by remember { mutableStateOf(item.title) }
        AlertDialog(
            onDismissRequest = { rename = false },
            title = { Text("이름 고치기", fontSize = Size.body18) },
            text = { Input(t, { t = it }, "이름") },
            confirmButton = { TextButton({ onSave(item.copy(title = t.trim().ifEmpty { item.title })); rename = false }) { Text("확인", fontSize = Size.body) } },
            dismissButton = { TextButton({ rename = false }) { Text("취소", fontSize = Size.body) } },
        )
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("박물관에서 뺄까요?", fontSize = Size.body18) },
            text = { Text(if (item.file != null) "파일은 미니 갤러리에 남아요. 갤러리에서 지울 수 있어요." else "링크만 빠져요.", fontSize = Size.sub) },
            confirmButton = {
                TextButton({
                    confirm = false
                    val next = order.getOrNull(idx + 1) ?: order.getOrNull(idx - 1)
                    onRemove(item.id)
                    if (next != null) id = next.id else onBack()
                }) { Text("빼기", color = Ink.danger, fontSize = Size.body) }
            },
            dismissButton = { TextButton({ confirm = false }) { Text("취소", fontSize = Size.body) } },
        )
    }
}

@Composable
private fun ZoomImage(path: String?, desc: String) {
    var scale by remember { mutableFloatStateOf(1f) }
    var ox by remember { mutableFloatStateOf(0f) }
    var oy by remember { mutableFloatStateOf(0f) }
    Box(
        Modifier
            .fillMaxWidth()
            .aspectRatio(3f / 4f)
            .clip(RoundedCornerShape(10.dp))
            .background(Color.Black)
            .pointerInput(path) {
                detectTransformGestures { _, pan, zoom, _ ->
                    scale = (scale * zoom).coerceIn(1f, 6f)
                    if (scale == 1f) { ox = 0f; oy = 0f } else { ox += pan.x; oy += pan.y }
                }
            },
    ) {
        Thumb(path, desc, Modifier.fillMaxSize().graphicsLayer { scaleX = scale; scaleY = scale; translationX = ox; translationY = oy }, crop = false)
    }
}

// ======================= 박물관에 추가 =======================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MuseumAddScreen(
    data: AppData,
    initialUrl: String,
    initialTab: Int,
    importMedia: suspend (Uri) -> ImportedMedia,
    saveThumb: suspend (String) -> String?,
    galleryFiles: List<String>,
    onBack: () -> Unit,
    onSave: (List<MuseumItem>) -> Unit,
    onAddCategory: (String) -> Unit,
) {
    var tab by rememberSaveable { mutableStateOf(initialTab) }
    var category by rememberSaveable { mutableStateOf(data.categories.firstOrNull() ?: "기본") }
    val scope = rememberCoroutineScope()

    // 유튜브
    var ytUrl by rememberSaveable { mutableStateOf(if (Net.kindOfLink(initialUrl) == MuseumKind.YOUTUBE) initialUrl else "") }
    val yt = Net.youtubeId(ytUrl)
    var start by rememberSaveable { mutableFloatStateOf(Net.youtubeStart(ytUrl)) }
    var end by rememberSaveable { mutableFloatStateOf(0f) }
    var startText by rememberSaveable { mutableStateOf(Net.mmss(start)) }
    var endText by rememberSaveable { mutableStateOf("") }
    var ytName by rememberSaveable { mutableStateOf("") }
    val control = remember(yt?.first) { YtControl() }
    var addMuted by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(yt?.first) {
        if (yt != null && ytName.isBlank()) Net.youtubeTitle(ytUrl)?.let { ytName = it.first }
        if (yt != null) { start = Net.youtubeStart(ytUrl); startText = Net.mmss(start) }
    }

    // 사진·영상
    val queue = remember { mutableStateListOf<ImportedMedia>() }
    var busy by remember { mutableStateOf(false) }
    var galleryOpen by remember { mutableStateOf(false) }
    val pickMany = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(30)) { uris ->
        if (uris.isNotEmpty()) scope.launch {
            busy = true
            uris.forEach { u -> runCatching { importMedia(u) }.getOrNull()?.let { queue += it } }
            busy = false
        }
    }

    // X·인스타
    var linkUrl by rememberSaveable { mutableStateOf(if (Net.kindOfLink(initialUrl) != MuseumKind.YOUTUBE) initialUrl else "") }
    var linkName by rememberSaveable { mutableStateOf("") }
    var linkThumb by rememberSaveable { mutableStateOf<String?>(null) }
    var linkTried by remember { mutableStateOf(false) }
    val pickThumb = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { linkThumb = runCatching { importMedia(uri).path }.getOrNull() }
    }
    LaunchedEffect(linkUrl) {
        linkTried = false
        if (linkUrl.startsWith("http")) {
            val (title, image) = Net.preview(linkUrl)
            if (linkName.isBlank()) title?.let { linkName = it }
            if (linkThumb == null && image != null) linkThumb = saveThumb(image)
            linkTried = true
        }
    }

    fun save() {
        when (tab) {
            0 -> if (yt != null) onSave(listOf(MuseumItem(
                id = UUID.randomUUID().toString().take(12), kind = MuseumKind.YOUTUBE, title = ytName.ifBlank { "유튜브 클립" },
                category = category, url = ytUrl.trim(), videoId = yt.first, shorts = yt.second, startSec = start, endSec = end,
            )))
            1 -> if (queue.isNotEmpty()) onSave(queue.mapIndexed { i, m ->
                val kind = when (m.type) { BgType.GIF -> MuseumKind.GIF; BgType.VIDEO -> MuseumKind.VIDEO; else -> MuseumKind.PHOTO }
                MuseumItem(id = UUID.randomUUID().toString().take(12), kind = kind, title = "${kindBadge(MuseumItem("", kind, ""))} ${i + 1}", category = category, file = m.path)
            })
            2 -> if (linkUrl.startsWith("http")) onSave(listOf(MuseumItem(
                id = UUID.randomUUID().toString().take(12), kind = Net.kindOfLink(linkUrl).let { if (it == MuseumKind.YOUTUBE) MuseumKind.LINK else it },
                title = linkName.ifBlank { "게시물" }, category = category, url = linkUrl.trim(), thumb = linkThumb,
            )))
        }
    }
    val canSave = when (tab) { 0 -> yt != null; 1 -> queue.isNotEmpty() && !busy; else -> linkUrl.startsWith("http") }

    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 12.dp)) {
        TopBar("박물관에 추가", onBack = onBack) { Pill(if (busy) "불러오는 중" else "저장", { if (canSave) save() }, primary = canSave) }
        Segmented(listOf("유튜브", "사진·영상", "X·인스타"), tab) { tab = it }
        VGap(8.dp)
        Column(Modifier.verticalScroll(rememberScrollState())) {
            when (tab) {
                0 -> {
                    if (yt != null) {
                        Box(Modifier.fillMaxWidth().aspectRatio(16f / 9f).clip(RoundedCornerShape(10.dp)).background(Color.Black)) {
                            YouTubePlayer(yt.first, start, end, addMuted, control, Modifier.fillMaxSize())
                        }
                        control.error?.let { Hint(it) }
                        VGap(6.dp)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Pill(if (addMuted) "소리 켜기" else "소리 끄기", { addMuted = !addMuted })
                            Pill("구간 처음부터", { control.seek(start) })
                        }
                        val dur = control.duration
                        if (dur > 0) {
                            RangeSlider(
                                value = start.coerceIn(0f, dur)..(if (end > 0) end else dur).coerceIn(0f, dur),
                                onValueChange = { r -> start = r.start; end = if (r.endInclusive >= dur - 0.5f) 0f else r.endInclusive; startText = Net.mmss(start); endText = if (end > 0) Net.mmss(end) else "" },
                                onValueChangeFinished = { control.seek(start) },
                                valueRange = 0f..dur,
                                colors = SliderDefaults.colors(thumbColor = Color(0xFFE53935), activeTrackColor = Color(0xFFE53935), inactiveTrackColor = Ink.chip),
                            )
                            Row {
                                Text("${Net.mmss(start)} – ${Net.mmss(if (end > 0) end else dur)}", fontSize = Size.sub, color = Ink.sub, modifier = Modifier.weight(1f))
                                Text("${((if (end > 0) end else dur) - start).toInt()}초 구간", fontSize = Size.sub, color = Ink.sub)
                            }
                        }
                        VGap(8.dp)
                    }
                    Panel(modifier = Modifier.fillMaxWidth()) {
                        SectionLabel("유튜브 링크")
                        Input(ytUrl, { ytUrl = it; ytName = "" }, "https://youtu.be/… (붙여넣기)")
                        if (ytUrl.isNotBlank() && yt == null) Hint("유튜브 영상 링크가 아닌 것 같아요.")
                        if (yt != null) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Column(Modifier.weight(1f)) {
                                    SectionLabel("시작")
                                    Input(startText, { startText = it; Net.parseTime(it)?.let { s -> start = s } }, "0:00")
                                    Pill("지금 위치", { start = control.current; startText = Net.mmss(start) })
                                }
                                Column(Modifier.weight(1f)) {
                                    SectionLabel("끝 (비우면 끝까지)")
                                    Input(endText, { endText = it; end = Net.parseTime(it) ?: 0f }, "끝까지")
                                    Pill("지금 위치", { end = control.current; endText = Net.mmss(end) })
                                }
                            }
                            Hint("영상을 보다가 '지금 위치'를 누르면 그 시각이 들어가요. 저장하면 이 구간만 반복해서 봐요.")
                            SectionLabel("이름")
                            Input(ytName, { ytName = it }, "영상 제목")
                        }
                    }
                }
                1 -> {
                    Panel(modifier = Modifier.fillMaxWidth()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Pill("폰 갤러리에서", { pickMany.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo)) }, primary = true)
                            Pill("미니 갤러리에서", { galleryOpen = true })
                        }
                        Hint("여러 개를 한 번에 고를 수 있어요. 원본 크기 그대로 넣어요.")
                    }
                    VGap(8.dp)
                    Panel(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("올릴 파일 ${queue.size}개", fontSize = Size.body18, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            if (queue.isNotEmpty()) Pill("모두 빼기", { queue.clear() })
                        }
                        if (queue.isEmpty()) Hint(if (busy) "불러오는 중…" else "아직 고른 파일이 없어요.")
                        else Hint("저장하면 ${queue.size}개가 각각 따로 전시돼요.")
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            queue.toList().forEach { m ->
                                Box(Modifier.size(96.dp).clip(RoundedCornerShape(8.dp))) {
                                    Thumb(m.path, "올릴 파일", Modifier.fillMaxSize())
                                    Text(sizeText(File(m.path).length()), fontSize = 11.sp, color = Color.White, modifier = Modifier.align(Alignment.BottomStart).padding(3.dp).background(Color(0xB3000000)).padding(horizontal = 3.dp))
                                    Text(when (m.type) { BgType.GIF -> "GIF"; BgType.VIDEO -> "영상"; else -> "사진" }, fontSize = 11.sp, color = Color(0xFF111111), modifier = Modifier.align(Alignment.TopEnd).padding(3.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFFFFE36E)).padding(horizontal = 4.dp))
                                    Box(Modifier.align(Alignment.BottomEnd).size(36.dp).clickable(onClickLabel = "빼기") { queue.remove(m) }, contentAlignment = Alignment.Center) {
                                        Box(Modifier.size(22.dp).clip(RoundedCornerShape(50)).background(Color(0xCC000000)), contentAlignment = Alignment.Center) { LineIcon(Icon.CLOSE, Color.White, 14.dp) }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    Panel(modifier = Modifier.fillMaxWidth()) {
                        SectionLabel("게시물 링크")
                        Input(linkUrl, { linkUrl = it.trim(); linkName = ""; linkThumb = null }, "https://x.com/… 또는 instagram.com/…")
                        Hint("X·인스타 앱에서 '공유 → D-day 박물관'을 누르면 링크가 바로 들어와요.")
                    }
                    if (linkUrl.startsWith("http")) {
                        VGap(8.dp)
                        Panel(modifier = Modifier.fillMaxWidth()) {
                            Box(Modifier.fillMaxWidth().aspectRatio(16f / 10f).clip(RoundedCornerShape(8.dp))) {
                                Thumb(linkThumb, "썸네일", Modifier.fillMaxSize())
                                Box(Modifier.padding(6.dp)) { KindBadge(MuseumItem("", Net.kindOfLink(linkUrl), "")) }
                            }
                            Hint(if (!linkTried) "미리보기를 가져오는 중…" else if (linkThumb == null) "미리보기를 못 가져왔어요(X·인스타는 막혀 있을 때가 많아요). 썸네일을 직접 넣을 수 있어요." else "가져온 미리보기")
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Pill("썸네일 바꾸기", { pickThumb.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) })
                                Pill("스크린샷으로", { pickThumb.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) })
                            }
                            SectionLabel("이름")
                            Input(linkName, { linkName = it }, "게시물 이름")
                        }
                    }
                }
            }
            VGap(8.dp)
            Panel(modifier = Modifier.fillMaxWidth()) {
                SectionLabel(if (tab == 1 && queue.size > 1) "분류 (${queue.size}개 모두에 붙어요)" else "분류")
                CategoryPicker(data.categories, category, { category = it }, onAddCategory)
            }
            VGap(32.dp)
        }
    }
    if (galleryOpen) GalleryPickDialog(galleryFiles, multi = true, onDismiss = { galleryOpen = false }) { p ->
        val f = File(p)
        val type = when (f.extension.lowercase()) { "gif" -> BgType.GIF; "mp4", "webm", "mov", "3gpp", "mkv" -> BgType.VIDEO; else -> BgType.IMAGE }
        if (queue.none { it.path == p }) queue += ImportedMedia(p, type, 0L)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryPicker(all: List<String>, selected: String, onPick: (String) -> Unit, onAdd: (String) -> Unit) {
    var adding by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        all.forEach { c -> Chip(c, c == selected, { onPick(c) }) }
        Chip("+ 새 분류", false, { adding = true }, outlined = true)
    }
    if (adding) {
        AlertDialog(
            onDismissRequest = { adding = false },
            title = { Text("새 분류", fontSize = Size.body18) },
            text = { Input(name, { name = it }, "예: 명조, 실버 팰리스") },
            confirmButton = { TextButton({ if (name.isNotBlank()) { onAdd(name.trim()); onPick(name.trim()) }; name = ""; adding = false }) { Text("추가", fontSize = Size.body) } },
            dismissButton = { TextButton({ adding = false }) { Text("취소", fontSize = Size.body) } },
        )
    }
}
