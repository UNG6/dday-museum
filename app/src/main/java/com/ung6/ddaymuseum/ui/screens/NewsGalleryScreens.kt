package com.ung6.ddaymuseum.ui.screens

import com.ung6.ddaymuseum.ui.rememberLeave
import com.ung6.ddaymuseum.ui.ConfirmDialog
import androidx.compose.foundation.horizontalScroll
import android.os.StatFs
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ung6.ddaymuseum.data.AppData
import com.ung6.ddaymuseum.data.Channel
import com.ung6.ddaymuseum.data.ChannelKind
import com.ung6.ddaymuseum.data.NewsItem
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
import com.ung6.ddaymuseum.ui.SettingRow
import com.ung6.ddaymuseum.ui.Size
import com.ung6.ddaymuseum.ui.Thumb
import com.ung6.ddaymuseum.ui.Toggle
import com.ung6.ddaymuseum.ui.TopBar
import com.ung6.ddaymuseum.ui.VGap
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

private fun ago(ms: Long): String {
    val m = (System.currentTimeMillis() - ms) / 60_000
    return when {
        m < 1 -> "방금"
        m < 60 -> "${m}분 전"
        m < 60 * 24 -> "${m / 60}시간 전"
        m < 60 * 24 * 30 -> "${m / 60 / 24}일 전"
        else -> "${m / 60 / 24 / 30}달 전"
    }
}

// ======================= 새 소식 =======================

@Composable
fun NewsScreen(
    data: AppData,
    onBack: () -> Unit,
    onMakeClip: (String) -> Unit,
    onAddChannel: () -> Unit,
    onEditChannel: (String) -> Unit,
    onRefresh: ((Int) -> Unit) -> Unit,
    onSeen: (Collection<String>) -> Unit,
    onPlay: (NewsItem) -> Unit = {},
) {
    val ctx = LocalContext.current
    var filter by rememberSaveable { mutableStateOf("all") } // all | yt | shorts | <channelId>
    var onlyNew by rememberSaveable { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    val yt = data.channels.filter { it.kind == ChannelKind.YOUTUBE }
    val links = data.channels.filter { it.kind != ChannelKind.YOUTUBE }
    val list = data.news.filter {
        when (filter) { "all" -> true; "yt" -> !it.shorts; "shorts" -> it.shorts; else -> it.channelId == filter }
    }.filter { !onlyNew || !it.seen }

    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 12.dp)) {
        TopBar("새 소식", onBack = onBack) {
            Pill("새로 확인", { status = "확인 중…"; onRefresh { n -> status = if (n < 0) "가져오지 못했어요. 인터넷을 확인해 주세요" else if (n == 0) "새 영상이 없어요" else "새 영상 ${n}개" } })
        }
        ChipRow {
            Chip("전체 ${data.news.size}", filter == "all", { filter = "all" })
            Chip("유튜브 ${data.news.count { !it.shorts }}", filter == "yt", { filter = "yt" })
            Chip("쇼츠 ${data.news.count { it.shorts }}", filter == "shorts", { filter = "shorts" })
            yt.forEach { c -> Chip("${c.name} ${data.news.count { it.channelId == c.channelId }}", filter == c.channelId, { filter = c.channelId }) }
            Chip(if (onlyNew) "새것만 ✓" else "새것만", onlyNew, { onlyNew = !onlyNew }, outlined = true)
        }
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Panel(modifier = Modifier.fillMaxWidth()) {
                Text("새 영상 · ${data.settings.newsEveryHours}시간마다 확인" + (status?.let { " · $it" } ?: ""), fontSize = Size.sub, color = Ink.sub)
                if (yt.isEmpty()) {
                    Hint("아직 유튜브 채널이 없어요. 아래 '+ 추가'로 채널을 넣으면 새 영상이 여기 모여요.")
                } else if (list.isEmpty()) Hint("보여 줄 영상이 없어요.")
                list.take(60).forEach { n -> NewsRow(n, { onSeen(listOf(n.videoId)); onPlay(n) }) { onSeen(listOf(n.videoId)); onMakeClip(if (n.shorts) "https://www.youtube.com/shorts/${n.videoId}" else "https://www.youtube.com/watch?v=${n.videoId}") } }
                if (list.any { !it.seen }) Pill("모두 읽음으로", { onSeen(list.map { it.videoId }) })
            }
            VGap(10.dp)
            Panel(modifier = Modifier.fillMaxWidth()) {
                SectionLabel("내 채널 · 누르면 그 앱에서 열려요")
                // 채널이 많아지면 옆으로 민다.
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    (yt + links).forEach { c ->
                        Column(
                            Modifier.width(100.dp).clip(RoundedCornerShape(10.dp)).background(Ink.chip).clickable { openLink(ctx, c.url) }.padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            ChannelDot(c)
                            Text(c.name, fontSize = Size.badge, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 4.dp))
                            Box(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { onEditChannel(c.id) }, contentAlignment = Alignment.Center) { Text("설정", fontSize = Size.sub, color = Ink.sub) }
                        }
                    }
                    Column(
                        Modifier.width(100.dp).clip(RoundedCornerShape(10.dp)).background(Ink.chip).clickable(onClick = onAddChannel).padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        LineIcon(Icon.PLUS, Ink.text, 28.dp)
                        Text("추가", fontSize = Size.badge)
                    }
                }
                Hint("X·인스타 계정은 이름·사진 미리보기와 바로가기만 들어가요. 새 글은 가져오지 않아요.")
            }
            VGap(24.dp)
        }
    }
}

@Composable
private fun ChannelDot(c: Channel) {
    val (bg, t) = when (c.kind) { ChannelKind.YOUTUBE -> Color(0xFFE53935) to "YT"; ChannelKind.X -> Color(0xFF111111) to "X"; ChannelKind.INSTAGRAM -> Color(0xFFC13584) to "인" }
    Box(Modifier.size(36.dp).clip(CircleShape).background(bg), contentAlignment = Alignment.Center) { Text(t, fontSize = 13.sp, color = Color.White, fontWeight = FontWeight.Bold) }
}

@Composable
private fun NewsRow(n: NewsItem, onOpen: () -> Unit, onClip: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp).clickable(onClick = onOpen), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.width(110.dp).aspectRatio(16f / 10f).clip(RoundedCornerShape(8.dp))) {
            Thumb(Net.thumbUrl(n.videoId), n.title, Modifier.fillMaxSize())
            Text(if (n.shorts) "YT 쇼츠" else "YT", fontSize = 12.sp, lineHeight = 15.sp, color = Color.White, fontWeight = FontWeight.Bold, modifier = Modifier.padding(4.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFFE53935)).padding(horizontal = 4.dp))
        }
        Column(Modifier.weight(1f).padding(start = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!n.seen) Box(Modifier.padding(end = 6.dp).size(7.dp).clip(CircleShape).background(Color(0xFFE53935)))
                Text(n.title, fontSize = Size.body, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            Text("${n.channelName} · ${ago(n.published)}", fontSize = Size.sub, color = Ink.sub, maxLines = 1)
            Pill("클립 만들기", onClip)
        }
    }
}

/** 새 영상을 앱 안에서 보기. YT 앱은 버튼을 눌렀을 때만 연다. */
@Composable
fun PlayScreen(n: NewsItem, onBack: () -> Unit, onClip: () -> Unit) {
    val ctx = LocalContext.current
    val control = remember { com.ung6.ddaymuseum.ui.YtControl() }
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 12.dp)) {
        TopBar(n.channelName, onBack = onBack)
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Box(Modifier.fillMaxWidth().aspectRatio(if (n.shorts) 9f / 14f else 16f / 9f).clip(RoundedCornerShape(10.dp)).background(Color.Black)) {
                com.ung6.ddaymuseum.ui.YouTubePlayer(n.videoId, 0f, 0f, false, control, Modifier.fillMaxSize(), loop = false)
            }
            control.error?.let { Hint(it) }
            VGap(8.dp)
            Text(n.title, fontSize = Size.body18, fontWeight = FontWeight.Bold)
            Text(ago(n.published), fontSize = Size.sub, color = Ink.sub)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Pill("클립 만들기", onClip, primary = true)
                Pill("YT 앱으로", { openLink(ctx, "https://www.youtube.com/watch?v=${n.videoId}") })
            }
        }
    }
}

// ======================= 채널 추가 =======================

@Composable
fun ChannelAddScreen(
    data: AppData,
    existing: Channel?,
    onBack: () -> Unit,
    onSave: (Channel) -> Unit,
    onDelete: () -> Unit,
    onAddCategory: (String) -> Unit,
) {
    var link by rememberSaveable { mutableStateOf(existing?.url ?: "") }
    var found by remember { mutableStateOf(existing) }
    var busy by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }
    var askDelete by remember { mutableStateOf(false) }
    var notify by remember { mutableStateOf(existing?.notify ?: true) }
    var shorts by remember { mutableStateOf(existing?.shorts ?: true) }
    var category by remember { mutableStateOf(existing?.category ?: data.categories.firstOrNull() ?: "기본") }
    val scope = rememberCoroutineScope()

    fun find() {
        val t = link.trim()
        if (t.isEmpty()) return
        err = null
        when (Net.channelKind(t)) {
            ChannelKind.YOUTUBE -> {
                busy = true
                scope.launch {
                    val r = Net.resolveYoutubeChannel(t)
                    busy = false
                    if (r == null) err = "채널을 찾지 못했어요. 채널 주소(youtube.com/@아이디)나 영상 링크를 넣어 보세요."
                    else found = Channel(existing?.id ?: UUID.randomUUID().toString().take(10), ChannelKind.YOUTUBE, r.second, "https://www.youtube.com/channel/${r.first}", r.first)
                }
            }
            else -> {
                val kind = Net.channelKind(t)
                val handle = t.trimEnd('/').substringAfterLast('/').substringBefore('?').removePrefix("@")
                val url = if (t.startsWith("http")) t else if (kind == ChannelKind.X) "https://x.com/$handle" else "https://www.instagram.com/$handle/"
                found = Channel(existing?.id ?: UUID.randomUUID().toString().take(10), kind, "@$handle", url)
            }
        }
    }

    val result = found?.copy(notify = notify, shorts = shorts, category = category)
    val leave = rememberLeave(if (existing == null) link.isNotBlank() else result != existing, result?.let { r -> { onSave(r) } }, onBack)
    if (askDelete) ConfirmDialog("'${existing?.name}' 채널을 뺄까요?", "모아 둔 새 소식도 같이 없어져요. 만들어 둔 클립은 남아요.", "빼기", { askDelete = false }, onDelete)
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 12.dp)) {
        TopBar(if (existing == null) "채널 추가" else "채널 설정", onBack = leave) {
            found?.let { f -> Pill("저장", { onSave(f.copy(notify = notify, shorts = shorts, category = category)) }, primary = true) }
        }
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Panel(modifier = Modifier.fillMaxWidth()) {
                SectionLabel("채널 링크")
                Input(link, { link = it }, "youtube.com/@… · x.com/… · instagram.com/…")
                Hint("채널 주소, @아이디, 영상·게시물 링크 아무거나 붙여 넣어도 돼요.")
                Pill(if (busy) "찾는 중…" else "찾기", { if (!busy) find() }, primary = found == null)
                err?.let { Text(it, fontSize = Size.sub, color = Ink.danger) }
            }
            found?.let { f ->
                VGap(10.dp)
                Panel(modifier = Modifier.fillMaxWidth()) {
                    SectionLabel("찾은 채널")
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ChannelDot(f)
                        Column(Modifier.padding(start = 10.dp)) {
                            Text(f.name, fontSize = Size.body18, fontWeight = FontWeight.Bold)
                            Text(if (f.kind == ChannelKind.YOUTUBE) "유튜브 채널 · 새 영상을 가져와요" else "바로가기만 (새 글은 가져오지 않아요)", fontSize = Size.sub, color = Ink.sub)
                        }
                    }
                }
                VGap(10.dp)
                Panel(modifier = Modifier.fillMaxWidth()) {
                    if (f.kind == ChannelKind.YOUTUBE) {
                        SettingRow("새 영상 알림", null) { Toggle(notify) { notify = it } }
                        SettingRow("쇼츠도 가져오기", null) { Toggle(shorts) { shorts = it } }
                    }
                    SectionLabel("분류")
                    CategoryPicker(data.categories, category, { category = it }, onAddCategory)
                }
            }
            if (existing != null) {
                VGap(10.dp)
                Pill("채널 빼기", { askDelete = true }, danger = true)
            }
            VGap(24.dp)
        }
    }
}

// ======================= 미니 갤러리 =======================

private enum class GFilter(val label: String) { ALL("전체"), PHOTO("사진"), GIF("GIF"), VIDEO("영상"), UNUSED("안 쓰는 것") }

private fun gtype(f: File) = when (f.extension.lowercase()) {
    "gif" -> GFilter.GIF
    "mp4", "webm", "mov", "3gpp", "mkv", "x-matroska" -> GFilter.VIDEO
    else -> GFilter.PHOTO
}

@Composable
fun GalleryScreen(
    data: AppData,
    files: List<File>,
    usage: (String) -> List<String>,
    onHome: () -> Unit,
    onDelete: (Collection<String>) -> Unit,
) {
    val ctx = LocalContext.current
    var filter by rememberSaveable { mutableStateOf(GFilter.ALL) }
    var bySize by rememberSaveable { mutableStateOf(true) }
    var selecting by rememberSaveable { mutableStateOf(false) }
    val picked = remember { mutableStateListOf<String>() }
    var detail by remember { mutableStateOf<File?>(null) }
    var confirm by remember { mutableStateOf(false) }
    val used = remember(data, files) { files.associate { it.absolutePath to usage(it.absolutePath) } }
    val shown = files.filter {
        when (filter) { GFilter.ALL -> true; GFilter.UNUSED -> used[it.absolutePath].isNullOrEmpty(); else -> gtype(it) == filter }
    }.let { l -> if (bySize) l.sortedByDescending { it.length() } else l.sortedByDescending { it.lastModified() } }
    val appBytes = remember(files) { files.sumOf { it.length() } + (File(ctx.filesDir, "fonts").listFiles()?.sumOf { it.length() } ?: 0L) + File(ctx.filesDir, "app.json").length() }
    val free = remember { runCatching { StatFs(ctx.filesDir.absolutePath).availableBytes }.getOrDefault(0L) }

    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 12.dp)) {
        TopBar("저장 공간", onBack = onHome) {
            Pill(if (selecting) "다 됐어요" else "선택", { selecting = !selecting; picked.clear() }, primary = selecting)
        }
        Panel(modifier = Modifier.fillMaxWidth()) {
            Row { Text("앱이 쓰는 공간", fontSize = Size.body, modifier = Modifier.weight(1f)); Text(sizeText(appBytes), fontSize = Size.body18, fontWeight = FontWeight.Bold) }
            VGap(6.dp)
            Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(Ink.chip)) {
                val frac = if (appBytes + free > 0) appBytes.toFloat() / (appBytes + free) else 0f
                Box(Modifier.fillMaxWidth(frac.coerceIn(0.01f, 1f)).height(6.dp).clip(RoundedCornerShape(3.dp)).background(Ink.chipOn))
            }
            Text("폰 남은 공간 약 ${sizeText(free)}", fontSize = Size.sub, color = Ink.sub, modifier = Modifier.padding(top = 4.dp))
        }
        VGap(6.dp)
        ChipRow {
            GFilter.entries.forEach { f ->
                val n = files.count { if (f == GFilter.ALL) true else if (f == GFilter.UNUSED) used[it.absolutePath].isNullOrEmpty() else gtype(it) == f }
                Chip("${f.label} $n", filter == f, { filter = f })
            }
            Chip(if (bySize) "크기순 ▾" else "최신순 ▾", false, { bySize = !bySize }, outlined = true)
        }
        if (selecting) Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${picked.size}개 고름", fontSize = Size.body, modifier = Modifier.weight(1f))
            Pill("모두 고르기", { picked.clear(); picked.addAll(shown.map { it.absolutePath }) })
            Pill("지우기", { if (picked.isNotEmpty()) confirm = true }, danger = true)
        }
        if (shown.isEmpty()) {
            Panel(modifier = Modifier.fillMaxWidth()) {
                Text(if (files.isEmpty()) "아직 올린 파일이 없어요" else "여기에 맞는 파일이 없어요", fontSize = Size.body18, fontWeight = FontWeight.Bold)
                Hint("배경, 박물관, 달력 그림으로 고른 파일이 여기 모여요. 앱 안에 복사해 두어서 폰 사진첩에서 지워도 남아요.")
            }
        } else {
            LazyVerticalGrid(GridCells.Fixed(3), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxSize().padding(top = 6.dp)) {
                items(shown, key = { it.absolutePath }) { f ->
                    val p = f.absolutePath
                    val sel = p in picked
                    Box(
                        Modifier
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .then(if (sel) Modifier.border(3.dp, Ink.accent, RoundedCornerShape(8.dp)) else Modifier)
                            .clickable { if (selecting) { if (sel) picked.remove(p) else picked.add(p) } else detail = f },
                    ) {
                        Thumb(p, f.name, Modifier.fillMaxSize())
                        if (!used[p].isNullOrEmpty()) Text("사용 중", fontSize = 12.sp, lineHeight = 15.sp, color = Color(0xFF111111), modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xE6FFFFFF)).padding(horizontal = 4.dp))
                        Text(sizeText(f.length()), fontSize = 12.sp, lineHeight = 15.sp, color = Color.White, modifier = Modifier.align(Alignment.BottomStart).padding(4.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xB3000000)).padding(horizontal = 4.dp))
                        if (gtype(f) != GFilter.PHOTO) Text(gtype(f).label, fontSize = 12.sp, lineHeight = 15.sp, color = Color(0xFF111111), modifier = Modifier.align(Alignment.TopStart).padding(4.dp).clip(RoundedCornerShape(4.dp)).background(Color(0xFFFFE36E)).padding(horizontal = 4.dp))
                        if (selecting) Box(Modifier.align(Alignment.BottomEnd).padding(4.dp).size(22.dp).clip(CircleShape).background(if (sel) Ink.accent else Color(0x99000000)), contentAlignment = Alignment.Center) {
                            if (sel) LineIcon(Icon.CHECK, Color.White, 16.dp)
                        }
                    }
                }
            }
        }
    }
    detail?.let { f ->
        val u = used[f.absolutePath].orEmpty()
        AlertDialog(
            onDismissRequest = { detail = null },
            title = { Text("${gtype(f).label} · ${sizeText(f.length())}", fontSize = Size.body18) },
            text = {
                Column {
                    Thumb(f.absolutePath, f.name, Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(8.dp)), crop = false)
                    VGap(8.dp)
                    Text(if (u.isEmpty()) "어디에도 안 쓰여요." else "쓰는 곳: " + u.joinToString(", "), fontSize = Size.sub)
                }
            },
            confirmButton = { TextButton({ detail = null }) { Text("닫기", fontSize = Size.body) } },
            dismissButton = { TextButton({ picked.clear(); picked.add(f.absolutePath); detail = null; confirm = true }) { Text("지우기", color = Ink.danger, fontSize = Size.body) } },
        )
    }
    if (confirm) {
        val inUse = picked.count { !used[it].isNullOrEmpty() }
        AlertDialog(
            onDismissRequest = { confirm = false; if (!selecting) picked.clear() },
            title = { Text("${picked.size}개를 지울까요?", fontSize = Size.body18) },
            text = { Text(if (inUse > 0) "그중 ${inUse}개는 쓰는 중이에요. 지우면 그 배경·전시물·달력 그림도 빠져요." else "되돌릴 수 없어요.", fontSize = Size.sub) },
            confirmButton = { TextButton({ onDelete(picked.toList()); picked.clear(); confirm = false; selecting = false }) { Text("지우기", color = Ink.danger, fontSize = Size.body) } },
            dismissButton = { TextButton({ confirm = false; if (!selecting) picked.clear() }) { Text("취소", fontSize = Size.body) } },
        )
    }
}

/** 미니 갤러리에서 고르기(달력 그림·박물관 추가에서 쓴다). */
@Composable
fun GalleryPickDialog(files: List<String>, multi: Boolean = false, onDismiss: () -> Unit, onPick: (String) -> Unit) {
    val picked = remember { mutableStateListOf<String>() }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("앱에 있는 파일에서 고르기", fontSize = Size.body18) },
        text = {
            if (files.isEmpty()) Text("아직 올린 파일이 없어요.", fontSize = Size.body)
            else LazyVerticalGrid(GridCells.Fixed(3), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.heightIn(max = 420.dp)) {
                items(files) { p ->
                    val sel = p in picked
                    Box(
                        Modifier.aspectRatio(1f).clip(RoundedCornerShape(6.dp))
                            .then(if (sel) Modifier.border(3.dp, Ink.accent, RoundedCornerShape(6.dp)) else Modifier)
                            .clickable { if (multi) { if (sel) picked.remove(p) else picked.add(p) } else onPick(p) },
                    ) { Thumb(p, "파일", Modifier.fillMaxSize()) }
                }
            }
        },
        confirmButton = {
            if (multi) TextButton({ picked.forEach(onPick); onDismiss() }) { Text("${picked.size}개 넣기", fontSize = Size.body) }
            else TextButton(onDismiss) { Text("닫기", fontSize = Size.body) }
        },
        dismissButton = { if (multi) TextButton(onDismiss) { Text("취소", fontSize = Size.body) } },
    )
}
