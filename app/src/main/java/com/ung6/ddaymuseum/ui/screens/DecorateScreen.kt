package com.ung6.ddaymuseum.ui.screens

import com.ung6.ddaymuseum.ui.rememberPanelFloor
import com.ung6.ddaymuseum.ui.Panel
import com.ung6.ddaymuseum.ui.LocalPanelFloor
import androidx.compose.ui.draw.drawBehind
import androidx.compose.runtime.CompositionLocalProvider
import com.ung6.ddaymuseum.ui.rememberToday
import com.ung6.ddaymuseum.ui.rememberMediaSize
import com.ung6.ddaymuseum.ui.HomeMetrics
import com.ung6.ddaymuseum.logic.Place
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ung6.ddaymuseum.data.AppData
import com.ung6.ddaymuseum.data.Appear
import com.ung6.ddaymuseum.data.BgFit
import com.ung6.ddaymuseum.data.BgType
import com.ung6.ddaymuseum.data.DDay
import com.ung6.ddaymuseum.data.Decor
import com.ung6.ddaymuseum.data.FontKeys
import com.ung6.ddaymuseum.data.Idle
import com.ung6.ddaymuseum.data.ImportedMedia
import com.ung6.ddaymuseum.logic.DDayCalc
import com.ung6.ddaymuseum.ui.BackgroundLayer
import com.ung6.ddaymuseum.ui.Chip
import com.ung6.ddaymuseum.ui.ChipRow
import com.ung6.ddaymuseum.ui.Segmented
import com.ung6.ddaymuseum.ui.DecoratedDDayText
import com.ung6.ddaymuseum.ui.Fonts
import com.ung6.ddaymuseum.ui.Ink
import com.ung6.ddaymuseum.ui.LayoutSpec
import com.ung6.ddaymuseum.ui.Pill
import com.ung6.ddaymuseum.ui.SectionLabel
import com.ung6.ddaymuseum.ui.SettingRow
import com.ung6.ddaymuseum.ui.Size
import com.ung6.ddaymuseum.ui.Toggle
import com.ung6.ddaymuseum.ui.VGap
import com.ung6.ddaymuseum.ui.parseColor
import kotlinx.coroutines.launch
import java.time.LocalDate

private enum class DecoTab(val label: String) { BG("배경"), TEXT("글씨"), MOTION("모션"), SOUND("소리") }

private val swatches = listOf("#FFFFFF", "#F5F5F5", "#E9E4FF", "#4B3F8F", "#FFD27A", "#111111", "#FF9C9C", "#9CE5D6")
private val bgColors = listOf("#16141C", "#2B2140", "#1F2A44", "#3A2F5B", "#5A4BC9", "#F2E9DC", "#0F3B33", "#4A1E2B")
private val gradients = listOf(
    "#16141C" to "#3A2F5B", "#1F2A44" to "#5A4BC9", "#FFB7C5" to "#7A5CFF",
    "#0F3B33" to "#9CE5D6", "#2B2140" to "#FF9C9C", "#F2E9DC" to "#C9B6FF",
)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun DecorateScreen(
    d: DDay,
    data: AppData,
    layout: LayoutSpec,
    importMedia: suspend (Uri) -> ImportedMedia,
    addFont: suspend (Uri) -> String,
    onCancel: () -> Unit,
    onSave: (Decor) -> Unit,
) {
    var decor by remember(d.id) { mutableStateOf(d.decor) }
    var tab by rememberSaveable { mutableStateOf(DecoTab.BG) }
    var replay by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var importError by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val v = DDayCalc.view(d, rememberToday())
    val family = Fonts.family(decor.text.font.ifEmpty { data.settings.appFont }, data.customFonts)
    val tgt = layout.screen("deco", "tgt")
    val isHome = data.representativeId == d.id
    val sheet = layout.screen("deco", "sheet")
    val current by rememberUpdatedState(decor)
    // 바꾼 게 있으면 나가기 전에 물어본다.
    var askLeave by remember { mutableStateOf(false) }
    val changed = decor != d.decor
    val leave = { if (changed) askLeave = true else onCancel() }
    BackHandler { leave() }
    if (askLeave) {
        AlertDialog(
            onDismissRequest = { askLeave = false },
            title = { Text("꾸민 걸 저장할까요?", fontSize = Size.body18) },
            text = { Text("저장하지 않고 나가면 이번에 바꾼 게 없어져요.", fontSize = Size.sub) },
            confirmButton = { TextButton({ askLeave = false; if (!busy) onSave(decor) }) { Text("저장", fontSize = Size.body) } },
            dismissButton = {
                Row {
                    TextButton({ askLeave = false; onCancel() }) { Text("버리고 나가기", color = Ink.danger, fontSize = Size.body) }
                    TextButton({ askLeave = false }) { Text("계속 꾸미기", fontSize = Size.body) }
                }
            },
        )
    }

    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            busy = true
            runCatching { importMedia(uri) }
                .onSuccess { m -> decor = current.copy(bg = current.bg.copy(type = m.type, file = m.path, durationMs = m.durationMs, trimStartMs = 0, trimEndMs = 0, scale = 1f, offsetX = 0f, offsetY = 0f)); importError = false }
                .onFailure { importError = true }
            busy = false
        }
    }
    val pickFont = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            val key = addFont(uri)
            decor = current.copy(text = current.text.copy(font = key))
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val w = constraints.maxWidth.toFloat()
        val h = constraints.maxHeight.toFloat()
        val media = decor.bg.type in listOf(BgType.IMAGE, BgType.GIF, BgType.VIDEO)
        val density = LocalDensity.current

        val mediaSize = rememberMediaSize(decor.bg.file.takeIf { media })
        val liveSize by rememberUpdatedState(mediaSize)
        // 배경 탭: 끌어서 보일 부분·두 손가락으로 확대. 글씨 탭: 끌어서 옮기기·두 손가락으로 크기와 기울기.
        // 어디를 끌어도 되게 화면 전체가 손짓을 받는다.
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(tab) {
                    if (tab != DecoTab.BG && tab != DecoTab.TEXT) return@pointerInput
                    detectTransformGestures { _, pan, zoom, rot ->
                        if (tab == DecoTab.BG) {
                            val b = current.bg
                            if (b.type !in listOf(BgType.IMAGE, BgType.GIF, BgType.VIDEO)) return@detectTransformGestures
                            val moved = b.copy(
                                scale = (b.scale * zoom).coerceIn(if (b.fit == BgFit.CROP) 1f else 0.3f, 5f),
                                offsetX = (b.offsetX + pan.x / w).coerceIn(-5f, 5f),
                                offsetY = (b.offsetY + pan.y / h).coerceIn(-5f, 5f),
                            )
                            decor = current.copy(bg = liveSize?.let { Place.clamp(moved, it.first, it.second, w, h) } ?: moved)
                        } else {
                            val t = current.text
                            decor = current.copy(
                                text = t.copy(
                                    offsetX = (t.offsetX + pan.x / w).coerceIn(-0.45f, 0.45f),
                                    offsetY = (t.offsetY + pan.y / h).coerceIn(-0.12f, 0.75f),
                                    sizeSp = (t.sizeSp * zoom).coerceIn(20f, 200f),
                                    rotation = ((t.rotation + rot + 180f) % 360f) - 180f,
                                ),
                            )
                        }
                    }
                },
        ) { BackgroundLayer(decor.bg) }

        // 홈에서 칸이 놓이는 자리: 글씨를 옮길 때 겹치는지 보이게 점선으로
        if (tab == DecoTab.TEXT && isHome) {
            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                HomeMetrics.cards.values.filter { it.height > 1f }.forEach { r ->
                    drawRoundRect(
                        Color.White.copy(alpha = 0.55f), androidx.compose.ui.geometry.Offset(r.left, r.top), androidx.compose.ui.geometry.Size(r.width, r.height),
                        androidx.compose.ui.geometry.CornerRadius(12.dp.toPx()),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx(), pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(14f, 10f))),
                    )
                }
            }
        }

        // 꾸밀 글씨: 홈에서 실제로 보이는 자리에, 홈과 똑같은 칸을 깔고 보여 준다. 옮기면 칸이 사라지는 것도 홈과 같다.
        val shown = decor.text.onHome(decor.bg.type)
        val moved = decor.text.moved()
        val hero = layout.home("hero")
        val pad = 18.dp
        val top = with(density) { ((HomeMetrics.heroTop ?: (h * tgt.y / 100f)).toDp() - pad).coerceAtLeast(0.dp) }
        val label: @Composable () -> Unit = {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
                DecoratedDDayText(
                    caption = v.caption,
                    label = v.label,
                    dateText = v.dateText,
                    text = shown,
                    motion = decor.motion,
                    family = family,
                    playKey = replay,
                    modifier = Modifier
                        .graphicsLayer {
                            translationX = decor.text.offsetX * w
                            translationY = decor.text.offsetY * h
                        }
                        .drawBehind {
                            if (tab == DecoTab.TEXT) {
                                val m = 10.dp.toPx()
                                drawRoundRect(
                                    Color.White.copy(alpha = 0.7f), androidx.compose.ui.geometry.Offset(-m, -m / 2), androidx.compose.ui.geometry.Size(size.width + 2 * m, size.height + m),
                                    androidx.compose.ui.geometry.CornerRadius(12.dp.toPx()), style = androidx.compose.ui.graphics.drawscope.Stroke(1.dp.toPx()),
                                )
                            }
                        },
                )
            }
        }
        val floor = rememberPanelFloor(decor.bg)
        Box(Modifier.fillMaxWidth().padding(top = top), contentAlignment = Alignment.TopCenter) {
            if (moved) Box(Modifier.fillMaxWidth(hero.w / 100f).padding(pad)) { label() }
            else CompositionLocalProvider(LocalPanelFloor provides floor) {
                Panel(pa = hero.pa, radius = hero.r.dp, padding = pad, modifier = Modifier.fillMaxWidth(hero.w / 100f)) { label() }
            }
        }

        // 위 막대: 취소 · 꾸미기 · 저장
        Row(
            Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 12.dp)
                .heightIn(min = 56.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(50)).clickable(role = Role.Button, onClick = leave), contentAlignment = Alignment.Center) {
                Text("취소", fontSize = Size.body, fontWeight = FontWeight.SemiBold, color = Color.White, modifier = Modifier.clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.5f)).padding(horizontal = 18.dp, vertical = 9.dp))
            }
            Box(Modifier.weight(1f).padding(horizontal = 8.dp), contentAlignment = Alignment.Center) {
                Text(d.name, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, fontSize = Size.body, color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.clip(RoundedCornerShape(50)).background(Color.Black.copy(alpha = 0.5f)).padding(horizontal = 14.dp, vertical = 6.dp))
            }
            Pill(if (busy) "불러오는 중" else "저장", { if (!busy) onSave(decor) }, primary = true)
        }

        // 아래 시트
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .fillMaxHeight(((100f - sheet.y) / 100f).coerceIn(0.3f, 0.6f))
                .clip(RoundedCornerShape(topStart = sheet.r.dp, topEnd = sheet.r.dp))
                .background(Ink.sheet.copy(alpha = 0.6f + sheet.pa * 0.4f))
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        ) {
            Segmented(DecoTab.entries.map { it.label }, tab.ordinal) { tab = DecoTab.entries[it] }
            if (importError) Text("그 파일을 읽지 못했어요. 다른 파일을 골라 보세요.", fontSize = Size.sub, color = Ink.danger, modifier = Modifier.padding(top = 6.dp))
            VGap(10.dp)
            Column(Modifier.verticalScroll(rememberScrollState())) {
                when (tab) {
                    DecoTab.BG -> BgTab(decor, { decor = it }, onPickImage = {
                        pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }, onPickVideo = {
                        pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                    })
                    DecoTab.TEXT -> TextTab(decor, data, { decor = it }) {
                        pickFont.launch(arrayOf("font/ttf", "font/otf", "font/*", "application/x-font-ttf", "application/x-font-otf", "application/octet-stream"))
                    }
                    DecoTab.MOTION -> MotionTab(decor, { decor = it }) { replay++ }
                    DecoTab.SOUND -> SoundTab(decor) { decor = it }
                }
                VGap(16.dp)
            }
        }
    }
}

@Composable
private fun LabeledSlider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, valueText: String, onChange: (Float) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = Size.sub, color = Ink.sub, modifier = Modifier.weight(1f))
        Text(valueText, fontSize = Size.sub, color = Ink.sub)
    }
    Slider(value, onChange, valueRange = range, colors = sliderColors())
}

@Composable
private fun sliderColors() = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color.White, inactiveTrackColor = Ink.chip)

@Composable
private fun Swatches(colors: List<String>, selected: String, onPick: (String) -> Unit) {
    ChipRow {
        colors.forEach { c ->
            Box(
                Modifier
                    .size(48.dp)
                    .clickable(role = Role.RadioButton, onClickLabel = "색 $c") { onPick(c) },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(parseColor(c))
                        .border(if (c.equals(selected, true)) 3.dp else 1.dp, if (c.equals(selected, true)) Ink.accent else Ink.faint, CircleShape),
                )
            }
        }
    }
}

private fun mmss(ms: Long): String {
    val s = ms / 1000
    return "%d:%02d".format(s / 60, s % 60)
}

@Composable
private fun ColumnScope.BgTab(decor: Decor, set: (Decor) -> Unit, onPickImage: () -> Unit, onPickVideo: () -> Unit) {
    val b = decor.bg
    fun bg(change: (com.ung6.ddaymuseum.data.Background) -> com.ung6.ddaymuseum.data.Background) = set(decor.copy(bg = change(b)))
    SectionLabel("무엇을 깔까요?")
    ChipRow {
        Chip("사진·GIF", b.type == BgType.IMAGE || b.type == BgType.GIF, onPickImage)
        Chip("영상", b.type == BgType.VIDEO, onPickVideo)
        Chip("단색", b.type == BgType.COLOR, { bg { it.copy(type = BgType.COLOR) } })
        Chip("그라데이션", b.type == BgType.GRADIENT, { bg { it.copy(type = BgType.GRADIENT) } })
        Chip("없음", b.type == BgType.NONE, { bg { it.copy(type = BgType.NONE) } })
    }
    when (b.type) {
        BgType.COLOR -> { SectionLabel("색"); Swatches(bgColors, b.color1) { c -> bg { it.copy(color1 = c) } } }
        BgType.GRADIENT -> {
            SectionLabel("그라데이션")
            ChipRow {
                gradients.forEach { (c1, c2) ->
                    Box(Modifier.size(48.dp).clickable { bg { it.copy(color1 = c1, color2 = c2) } }, contentAlignment = Alignment.Center) {
                        Box(
                            Modifier.size(36.dp).clip(RoundedCornerShape(10.dp))
                                .background(Brush.verticalGradient(listOf(parseColor(c1), parseColor(c2))))
                                .border(if (b.color1 == c1 && b.color2 == c2) 3.dp else 1.dp, if (b.color1 == c1 && b.color2 == c2) Ink.accent else Ink.faint, RoundedCornerShape(10.dp)),
                        )
                    }
                }
            }
        }
        BgType.IMAGE, BgType.GIF, BgType.VIDEO -> {
            SectionLabel("맞추기")
            ChipRow {
                Chip("꽉 채우기", b.fit == BgFit.CROP, { bg { it.copy(fit = BgFit.CROP) } })
                Chip("전체 보이기", b.fit == BgFit.FIT, { bg { it.copy(fit = BgFit.FIT) } })
                Chip("전체 + 흐린 바탕", b.fit == BgFit.FIT_BLUR, { bg { it.copy(fit = BgFit.FIT_BLUR) } })
            }
            Text(if (b.fit == BgFit.CROP) "위의 사진을 끌어서 보일 부분을 고르고, 두 손가락으로 확대해요. 확대하면 자막·검은 테두리를 화면 밖으로 밀어낼 수 있어요." else "위의 사진을 끌어서 옮기고, 두 손가락으로 크기를 바꿔요.", fontSize = Size.sub, color = Ink.sub)
            Pill("위치·확대 처음대로", { bg { it.copy(scale = 1f, offsetX = 0f, offsetY = 0f) } })
            if (b.type == BgType.VIDEO && b.durationMs > 0) {
                val end = if (b.trimEndMs > 0) b.trimEndMs else b.durationMs
                Row(Modifier.fillMaxWidth()) {
                    Text("구간 (그 부분만 반복)", fontSize = Size.sub, color = Ink.sub, modifier = Modifier.weight(1f))
                    Text("${mmss(b.trimStartMs)} – ${mmss(end)}", fontSize = Size.sub, color = Ink.sub)
                }
                RangeSlider(
                    value = b.trimStartMs.toFloat()..end.toFloat(),
                    onValueChange = { r -> bg { it.copy(trimStartMs = r.start.toLong(), trimEndMs = if (r.endInclusive >= b.durationMs - 50) 0L else r.endInclusive.toLong()) } },
                    valueRange = 0f..b.durationMs.toFloat(),
                    colors = sliderColors(),
                )
            }
        }
        BgType.NONE -> Text("지금은 배경이 없어요. 위에서 사진·GIF나 영상을 고르면 홈 화면 배경이 되고, 단색·그라데이션도 고를 수 있어요.", fontSize = Size.body, color = Ink.sub, modifier = Modifier.padding(vertical = 8.dp))
    }
    if (b.type != BgType.NONE) {
        LabeledSlider("흐림", b.blur, 0f..1f, "${(b.blur * 100).toInt()}") { x -> bg { it.copy(blur = x) } }
        LabeledSlider("어둡게 덮기", b.dim, 0f..1f, "${(b.dim * 100).toInt()}") { x -> bg { it.copy(dim = x) } }
    }
}

@Composable
private fun ColumnScope.TextTab(decor: Decor, data: AppData, set: (Decor) -> Unit, onAddFont: () -> Unit) {
    val t = decor.text
    fun tx(change: (com.ung6.ddaymuseum.data.TextDecor) -> com.ung6.ddaymuseum.data.TextDecor) = set(decor.copy(text = change(t)))
    Text("위에서 끌면 글자가 옮겨지고, 두 손가락으로 키우거나 기울여요. 점선은 홈의 다른 칸 자리예요.", fontSize = Size.sub, color = Ink.sub)
    SectionLabel("글씨체")
    val current = t.font.ifEmpty { data.settings.appFont }
    ChipRow {
        Fonts.builtIn.forEach { f -> Chip(f.label, current == f.key, { tx { it.copy(font = f.key) } }) }
        data.customFonts.forEach { f -> Chip(f.name, current == FontKeys.custom(f.id), { tx { it.copy(font = FontKeys.custom(f.id)) } }) }
        Chip("+ 내 글씨체", false, onAddFont, outlined = true)
    }
    LabeledSlider("크기", t.sizeSp, 20f..200f, "${t.sizeSp.toInt()}") { x -> tx { it.copy(sizeSp = x) } }
    SectionLabel("색")
    Swatches(swatches, t.color) { c -> tx { it.copy(color = c) } }
    SettingRow("굵게", null) { Toggle(t.bold) { b -> tx { it.copy(bold = b) } } }
    SettingRow("그림자", null) { Toggle(t.shadow) { b -> tx { it.copy(shadow = b) } } }
    LabeledSlider("글자 간격", t.letterSpacing, -4f..12f, "%.1f".format(t.letterSpacing)) { x -> tx { it.copy(letterSpacing = x) } }
    Pill("위치·기울기 처음대로", { tx { it.copy(offsetX = 0f, offsetY = 0f, rotation = 0f) } })
}

private fun appearLabel(a: Appear) = when (a) {
    Appear.NONE -> "없음"
    Appear.FADE -> "페이드"
    Appear.GLITCH -> "지직거림"
    Appear.SHAKE -> "흔들림"
    Appear.RISE -> "아래서 떠오름"
    Appear.ZOOM -> "확대"
    Appear.TYPE -> "한 글자씩"
    Appear.BLUR -> "흐림에서 선명하게"
}

private fun idleLabel(i: Idle) = when (i) {
    Idle.STILL -> "멈춤"
    Idle.BREATHE -> "살짝 숨쉬기"
    Idle.GLITCH -> "가끔 지직거림"
}

@Composable
private fun ColumnScope.MotionTab(decor: Decor, set: (Decor) -> Unit, onReplay: () -> Unit) {
    val m = decor.motion
    fun mo(change: (com.ung6.ddaymuseum.data.Motion) -> com.ung6.ddaymuseum.data.Motion) { set(decor.copy(motion = change(m))); onReplay() }
    SectionLabel("등장 모션 (앱을 열거나 홈으로 돌아올 때 한 번)")
    ChipRow { Appear.entries.forEach { a -> Chip(appearLabel(a), m.appear == a, { mo { it.copy(appear = a) } }) } }
    LabeledSlider("나오는 시점", m.delaySec, 0f..10f, "%.1f초 뒤".format(m.delaySec)) { x -> set(decor.copy(motion = m.copy(delaySec = x))) }
    LabeledSlider("속도", m.speed, 0.5f..2f, "%.1f배".format(m.speed)) { x -> set(decor.copy(motion = m.copy(speed = x))) }
    SectionLabel("머무는 동안")
    ChipRow { Idle.entries.forEach { i -> Chip(idleLabel(i), m.idle == i, { mo { it.copy(idle = i) } }) } }
    Pill("다시 보기", onReplay)
    Text("위젯은 움직이지 않아서 모션이 적용되지 않아요.", fontSize = Size.sub, color = Ink.sub)
}

@Composable
private fun ColumnScope.SoundTab(decor: Decor, set: (Decor) -> Unit) {
    val b = decor.bg
    if (b.type != BgType.VIDEO) {
        Text("영상 배경일 때만 소리를 고를 수 있어요.", fontSize = Size.body, color = Ink.sub)
        return
    }
    SettingRow("영상 소리", null) { Toggle(b.sound) { s -> set(decor.copy(bg = b.copy(sound = s))) } }
    if (b.sound) LabeledSlider("볼륨", b.volume, 0f..1f, "${(b.volume * 100).toInt()}") { x -> set(decor.copy(bg = b.copy(volume = x))) }
    Text("폰이 무음·진동이면 소리를 내지 않아요.", fontSize = Size.sub, color = Ink.sub)
}
