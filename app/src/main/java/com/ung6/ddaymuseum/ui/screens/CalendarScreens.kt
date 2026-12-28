package com.ung6.ddaymuseum.ui.screens

import com.ung6.ddaymuseum.ui.rememberToday
import com.ung6.ddaymuseum.ui.rememberLeave
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.ung6.ddaymuseum.data.AppData
import com.ung6.ddaymuseum.data.Background
import com.ung6.ddaymuseum.data.BgType
import com.ung6.ddaymuseum.data.CalEvent
import com.ung6.ddaymuseum.data.CalImage
import com.ung6.ddaymuseum.data.CalImageMode
import com.ung6.ddaymuseum.data.CountMode
import com.ung6.ddaymuseum.data.Repeat
import com.ung6.ddaymuseum.logic.CalLogic
import com.ung6.ddaymuseum.logic.DDayCalc
import com.ung6.ddaymuseum.ui.BackgroundLayer
import com.ung6.ddaymuseum.ui.Chip
import com.ung6.ddaymuseum.ui.ChipRow
import com.ung6.ddaymuseum.ui.Hint
import com.ung6.ddaymuseum.ui.Icon
import com.ung6.ddaymuseum.ui.IconButton
import com.ung6.ddaymuseum.ui.Ink
import com.ung6.ddaymuseum.ui.Input
import com.ung6.ddaymuseum.ui.LayoutSpec
import com.ung6.ddaymuseum.ui.Panel
import com.ung6.ddaymuseum.ui.Pill
import com.ung6.ddaymuseum.ui.SectionLabel
import com.ung6.ddaymuseum.ui.Segmented
import com.ung6.ddaymuseum.ui.SettingRow
import com.ung6.ddaymuseum.ui.Size
import com.ung6.ddaymuseum.ui.Toggle
import com.ung6.ddaymuseum.ui.TopBar
import com.ung6.ddaymuseum.ui.VGap
import com.ung6.ddaymuseum.ui.parseColor
import kotlinx.coroutines.launch
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

val eventColors = listOf("#FFFFFF", "#FF8FB1", "#8FD3FF", "#9CE5B0", "#FFE36E", "#C9B6FF")
private val weekSun = listOf("일", "월", "화", "수", "목", "금", "토")
private val weekMon = listOf("월", "화", "수", "목", "금", "토", "일")

/** 그림 파일의 보이는 가로·세로(돌려 찍은 사진도 맞게). */
fun imageSize(path: String?): Pair<Int, Int>? = com.ung6.ddaymuseum.ui.MediaInfo.size(path)

/** 날짜 하나에 붙는 것: D-day 표시, 일정 점, 스티커. */
private data class DayMarks(val labels: List<String>, val colors: List<Color>, val sticker: String)

private fun marksFor(data: AppData, ym: YearMonth, today: LocalDate): Map<Int, DayMarks> {
    val ev = CalLogic.eventsByDay(data.events, ym)
    val dd = CalLogic.ddaysByDay(data, ym)
    return (ev.keys + dd.keys).associateWith { day ->
        val labels = mutableListOf<String>()
        dd[day].orEmpty().forEach { labels += DDayCalc.view(it, today).label }
        ev[day].orEmpty().forEach { e -> data.ddays.find { it.id == e.ddayId }?.let { labels += DDayCalc.view(it, today).label } }
        DayMarks(labels, ev[day].orEmpty().map { parseColor(it.color) }, ev[day].orEmpty().firstOrNull { it.sticker.isNotBlank() }?.sticker ?: "")
    }
}

// ======================= 월 달력 =======================

@Composable
fun CalendarScreen(
    data: AppData,
    layout: LayoutSpec,
    startMonth: YearMonth?,
    onHome: () -> Unit,
    onYear: (Int) -> Unit,
    onAddEvent: (LocalDate) -> Unit,
    onOpenEvent: (String) -> Unit,
    onOpenDDay: (String) -> Unit,
    onMonthImage: (YearMonth) -> Unit,
) {
    val today = rememberToday()
    var ym by rememberSaveable { mutableStateOf((startMonth ?: YearMonth.from(today)).toString()) }
    val month = YearMonth.parse(ym)
    var selected by rememberSaveable { mutableStateOf(today.toString()) }
    val sel = LocalDate.parse(selected)
    // 자정이 지나면, 어제를 보고 있던 경우 오늘로 옮긴다.
    var lastToday by rememberSaveable { mutableStateOf(today.toString()) }
    LaunchedEffect(today) {
        if (lastToday != today.toString()) {
            if (selected == lastToday) { selected = today.toString(); ym = YearMonth.from(today).toString() }
            lastToday = today.toString()
        }
    }
    val img = data.calendar.months[ym]?.takeIf { File(it.file).exists() }
    fun go(delta: Long) {
        val next = month.plusMonths(delta)
        ym = next.toString()
        selected = (if (YearMonth.from(today) == next) today else next.atDay(1)).toString()
    }

    val swipe = Modifier.pointerInput(ym) {
        var dx = 0f
        detectHorizontalDragGestures(onDragStart = { dx = 0f }, onDragEnd = { if (dx > 160) go(-1) else if (dx < -160) go(1) }) { _, d -> dx += d }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val landscape = maxWidth > maxHeight
        if (img != null && img.mode == CalImageMode.BG_ONLY) BackgroundLayer(Background(type = BgType.IMAGE, file = img.file, dim = 0.35f))
        else if (data.calendar.bg.type != BgType.NONE) BackgroundLayer(data.calendar.bg)

        val header: @Composable () -> Unit = {
            Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(Icon.HOME, "홈", onHome)
                Text(
                    "${month.year}. ${month.monthValue}",
                    fontSize = Size.title, fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f).clickable(onClickLabel = "오늘로") { ym = YearMonth.from(today).toString(); selected = today.toString() }.padding(start = 4.dp),
                )
                IconButton(Icon.BACK, "지난달", { go(-1) })
                IconButton(Icon.NEXT, "다음 달", { go(1) })
                IconButton(Icon.GRID, "12달 보기", { onYear(month.year) })
                IconButton(Icon.PLUS, "일정 추가", { onAddEvent(sel) })
            }
        }
        val grid: @Composable (Modifier) -> Unit = { m ->
            Panel(pa = layout.screen("cal", "bc").pa, radius = layout.screen("cal", "bc").r.dp, padding = 10.dp, modifier = m.then(swipe)) {
                if (img != null && img.mode != CalImageMode.BG_ONLY) {
                    ImageMonth(data, month, img, sel, today) { selected = it.toString() }
                } else {
                    MonthGrid(data, month, sel, today, cellMin = if (landscape) 34.dp else 52.dp) { selected = it.toString() }
                }
            }
        }
        val dayPanel: @Composable () -> Unit = {
            DayPanel(data, sel, today, layout, onAddEvent, onOpenEvent, onOpenDDay)
            VGap(10.dp)
            Panel(modifier = Modifier.fillMaxWidth(), padding = 6.dp) {
                SettingRow("이 달 그림 (받은 달력 이미지)", if (img != null) "바꾸기" else "넣기", { onMonthImage(month) })
            }
        }

        if (landscape) {
            Row(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(Modifier.weight(1.4f).fillMaxHeight().verticalScroll(rememberScrollState())) { grid(Modifier.fillMaxWidth()) }
                Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())) {
                    header()
                    dayPanel()
                }
            }
        } else {
            Column(
                Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 12.dp).verticalScroll(rememberScrollState()),
            ) {
                header()
                grid(Modifier.fillMaxWidth())
                VGap(10.dp)
                dayPanel()
                VGap(24.dp)
            }
        }
    }
}

/** 앱이 그리는 월 달력. */
@Composable
fun MonthGrid(data: AppData, ym: YearMonth, selected: LocalDate?, today: LocalDate, cellMin: Dp = 52.dp, compact: Boolean = false, onSelect: (LocalDate) -> Unit) {
    val marks = remember(data, ym) { marksFor(data, ym, today) }
    val first = CalLogic.firstCell(ym, false)
    val days = ym.lengthOfMonth()
    Row(Modifier.fillMaxWidth()) {
        weekSun.forEachIndexed { i, d ->
            Text(d, fontSize = if (compact) 9.sp else Size.sub, color = if (i == 0) Ink.danger else Ink.sub, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, maxLines = 1, softWrap = false)
        }
    }
    for (week in 0 until (first + days + 6) / 7) {
        Row(Modifier.fillMaxWidth()) {
            for (dow in 0..6) {
                val day = week * 7 + dow - first + 1
                Box(Modifier.weight(1f).heightIn(min = cellMin), contentAlignment = Alignment.TopCenter) {
                    if (day in 1..days) {
                        val date = ym.atDay(day)
                        val isSel = date == selected
                        val m = marks[day]
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .heightIn(min = cellMin)
                                .padding(if (compact) 0.dp else 1.dp)
                                .clip(RoundedCornerShape(if (compact) 3.dp else 8.dp))
                                .background(if (isSel) Ink.chip else Color.Transparent)
                                .clickable(role = Role.Button, onClickLabel = "${ym.monthValue}월 ${day}일") { onSelect(date) }
                                .padding(top = if (compact) 0.dp else 3.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text(
                                "$day",
                                fontSize = if (compact) 10.sp else Size.body,
                                lineHeight = if (compact) 11.sp else Size.body * 1.4f,
                                maxLines = 1,
                                softWrap = false,
                                fontWeight = if (date == today) FontWeight.Bold else FontWeight.Normal,
                                color = if (dow == 0) Ink.danger else Ink.text,
                                modifier = if (date == today && !compact) Modifier.border(1.5.dp, Ink.text, RoundedCornerShape(6.dp)).padding(horizontal = 5.dp) else Modifier,
                            )
                            if (m != null && !compact) {
                                if (m.sticker.isNotEmpty()) Text(m.sticker, fontSize = 11.sp)
                                m.labels.take(1).forEach { Text(it, fontSize = 11.sp, lineHeight = 13.sp, color = Ink.sub, maxLines = 1, overflow = TextOverflow.Clip) }
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    m.colors.take(3).forEach { c -> Box(Modifier.size(5.dp).clip(CircleShape).background(c)) }
                                }
                            } else if (m != null) {
                                Box(Modifier.size(3.dp).clip(CircleShape).background(Ink.text))
                            }
                        }
                    }
                }
            }
        }
    }
}

/** 받은 달력 그림 위에 날짜 칸을 맞춰 얹는다. */
@Composable
fun ImageMonth(data: AppData, ym: YearMonth, img: CalImage, selected: LocalDate?, today: LocalDate, onSelect: (LocalDate) -> Unit) {
    val size = remember(img.file) { imageSize(img.file) } ?: (3 to 4)
    val marks = remember(data, ym) { marksFor(data, ym, today) }
    BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(size.first.toFloat() / size.second).clip(RoundedCornerShape(8.dp))) {
        val w = maxWidth
        val h = maxHeight
        AsyncImage(model = File(img.file), contentDescription = "${ym.monthValue}월 달력 그림", contentScale = ContentScale.FillBounds, modifier = Modifier.fillMaxSize())
        for (day in 1..ym.lengthOfMonth()) {
            val r = CalLogic.cellRect(ym, img, day)
            val date = ym.atDay(day)
            val m = marks[day]
            Box(
                Modifier
                    .offset(w * r[0], h * r[1])
                    .size(w * r[2], h * r[3])
                    .then(if (img.mode == CalImageMode.COVER) Modifier.padding(1.dp).clip(RoundedCornerShape(4.dp)).background(Ink.panel(0.55f)) else Modifier)
                    .then(if (date == selected) Modifier.border(2.dp, Ink.accent, RoundedCornerShape(4.dp)) else Modifier)
                    .clickable(onClickLabel = "${ym.monthValue}월 ${day}일") { onSelect(date) },
                contentAlignment = Alignment.Center,
            ) {
                if (img.mode == CalImageMode.COVER) Text("$day", fontSize = 12.sp, color = Ink.text, fontWeight = if (date == today) FontWeight.Bold else FontWeight.Normal)
                if (m != null) {
                    Column(Modifier.align(Alignment.BottomCenter), horizontalAlignment = Alignment.CenterHorizontally) {
                        if (m.sticker.isNotEmpty()) Text(m.sticker, fontSize = 10.sp)
                        m.labels.firstOrNull()?.let {
                            Text(it, fontSize = 11.sp, lineHeight = 13.sp, color = Color.White, maxLines = 1, modifier = Modifier.clip(RoundedCornerShape(3.dp)).background(Color(0xB3000000)).padding(horizontal = 2.dp))
                        } ?: Box(Modifier.padding(bottom = 2.dp).size(5.dp).clip(CircleShape).background(m.colors.firstOrNull() ?: Color.White).border(0.5.dp, Color.Black.copy(alpha = 0.4f), CircleShape))
                    }
                }
                if (date == today && img.mode != CalImageMode.COVER) Box(Modifier.fillMaxSize().border(1.5.dp, Color.White, RoundedCornerShape(4.dp)))
            }
        }
    }
}

@Composable
private fun DayPanel(
    data: AppData,
    sel: LocalDate,
    today: LocalDate,
    layout: LayoutSpec,
    onAddEvent: (LocalDate) -> Unit,
    onOpenEvent: (String) -> Unit,
    onOpenDDay: (String) -> Unit,
) {
    val ym = YearMonth.from(sel)
    val events = CalLogic.eventsByDay(data.events, ym)[sel.dayOfMonth].orEmpty()
    val ddays = CalLogic.ddaysByDay(data, ym)[sel.dayOfMonth].orEmpty()
    val spec = layout.screen("cal", "day")
    Panel(pa = spec.pa, radius = spec.r.dp, modifier = Modifier.fillMaxWidth()) {
        Text(DDayCalc.dateText(sel), fontSize = Size.body18, fontWeight = FontWeight.Bold)
        VGap(4.dp)
        if (events.isEmpty() && ddays.isEmpty()) Hint("일정이 없어요.")
        ddays.forEach { d ->
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { onOpenDDay(d.id) }, verticalAlignment = Alignment.CenterVertically) {
                Text("D-day", fontSize = Size.badge, color = Ink.sub, modifier = Modifier.padding(end = 8.dp))
                Text(d.name, fontSize = Size.body, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(DDayCalc.view(d, today).label, fontSize = Size.body, fontWeight = FontWeight.Bold)
            }
        }
        events.forEach { e ->
            val linked = data.ddays.find { it.id == e.ddayId }
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable { onOpenEvent(e.id) }, verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(10.dp).clip(CircleShape).background(parseColor(e.color)))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text((if (e.sticker.isNotBlank()) e.sticker + " " else "") + e.name, fontSize = Size.body, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val sub = listOfNotNull(e.time ?: "하루 종일", e.memo.takeIf { it.isNotBlank() }).joinToString(" · ")
                    Text(sub, fontSize = Size.sub, color = Ink.sub, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                if (linked != null) Text(DDayCalc.view(linked, today).label, fontSize = Size.body, fontWeight = FontWeight.Bold)
            }
        }
        Pill("+ 일정 추가", { onAddEvent(sel) })
    }
}

// ======================= 12달 보기 / 한 장 전체 =======================

@Composable
fun YearScreen(
    data: AppData,
    year: Int,
    onBack: () -> Unit,
    onMonth: (YearMonth) -> Unit,
    onMonthImage: (YearMonth) -> Unit,
    onYearImage: (Int) -> Unit,
    onCalendar: ((com.ung6.ddaymuseum.data.CalendarDecor) -> com.ung6.ddaymuseum.data.CalendarDecor) -> Unit,
) {
    var y by rememberSaveable { mutableStateOf(year) }
    var tab by rememberSaveable { mutableStateOf(0) }
    var editing by rememberSaveable { mutableStateOf(false) }
    val today = rememberToday()
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 12.dp)) {
        TopBar(if (tab == 0) "${y}년" else "${y}년 전체", onBack = onBack) {
            IconButton(Icon.BACK, "작년", { y-- })
            IconButton(Icon.NEXT, "내년", { y++ })
            if (tab == 0) Pill(if (editing) "다 됐어요" else "편집", { editing = !editing }, primary = editing)
        }
        Segmented(listOf("달 고르기", "한 장 전체"), tab) { tab = it }
        VGap(8.dp)
        if (tab == 0) {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                for (r in 0 until 4) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        for (c in 0 until 3) {
                            val ym = YearMonth.of(y, r * 3 + c + 1)
                            val img = data.calendar.months[ym.toString()]
                            Column(
                                Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (YearMonth.from(today) == ym) Ink.chip else Ink.panel(0.2f))
                                    .clickable { if (editing) onMonthImage(ym) else onMonth(ym) }
                                    .padding(6.dp),
                            ) {
                                Text("${ym.monthValue}월", fontSize = Size.sub, fontWeight = FontWeight.Bold)
                                if (img != null && File(img.file).exists()) {
                                    AsyncImage(File(img.file), "${ym.monthValue}월 그림", contentScale = ContentScale.Crop, modifier = Modifier.fillMaxWidth().aspectRatio(0.8f).clip(RoundedCornerShape(6.dp)))
                                } else {
                                    MonthGrid(data, ym, null, today, cellMin = 14.dp, compact = true) { if (editing) onMonthImage(ym) else onMonth(ym) }
                                }
                                if (editing) Text(if (img != null) "그림 바꾸기" else "+ 그림", fontSize = Size.badge, color = Ink.accent)
                            }
                        }
                    }
                    VGap(6.dp)
                }
                Hint(if (editing) "달을 누르면 그 달에 달력 그림을 넣거나 고쳐요." else "달을 누르면 그 달로 가요. '편집'을 누르면 달마다 달력 그림을 넣을 수 있어요.")
                VGap(24.dp)
            }
        } else {
            FullYear(data, y, onMonth, onYearImage, onCalendar)
        }
    }
}

@Composable
private fun FullYear(
    data: AppData,
    y: Int,
    onMonth: (YearMonth) -> Unit,
    onYearImage: (Int) -> Unit,
    onCalendar: ((com.ung6.ddaymuseum.data.CalendarDecor) -> com.ung6.ddaymuseum.data.CalendarDecor) -> Unit,
) {
    val img = data.calendar.years[y.toString()]?.takeIf { File(it.file).exists() }
    val scope = rememberCoroutineScope()
    val scale = remember(y) { Animatable(1f) }
    val ox = remember(y) { Animatable(0f) }
    val oy = remember(y) { Animatable(0f) }
    var zoomed by remember(y) { mutableStateOf<Int?>(null) }
    Column(Modifier.verticalScroll(rememberScrollState())) {
        if (img == null) {
            Panel(modifier = Modifier.fillMaxWidth()) {
                Text("1년 달력 한 장을 넣어 보세요", fontSize = Size.body18, fontWeight = FontWeight.Bold)
                Hint("12달이 한 장에 들어간 그림이면, 달을 눌러 그 달만 크게 볼 수 있어요.")
                Pill("그림 넣기", { onYearImage(y) }, primary = true)
            }
        } else {
            val size = remember(img.file) { imageSize(img.file) } ?: (3 to 4)
            BoxWithConstraints(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(size.first.toFloat() / size.second)
                    .clip(RoundedCornerShape(12.dp))
                    .clipToBounds(),
            ) {
                val wPx = constraints.maxWidth.toFloat()
                val hPx = constraints.maxHeight.toFloat()
                Box(
                    Modifier
                        .fillMaxSize()
                        .pointerInput(img, data.calendar.zoomOnTap) {
                            detectTapGestures(
                                onDoubleTap = { scope.launch { launch { scale.animateTo(1f) }; launch { ox.animateTo(0f) }; launch { oy.animateTo(0f) } }; zoomed = null },
                                onTap = { p ->
                                    if (!data.calendar.zoomOnTap) return@detectTapGestures
                                    if (zoomed != null) { scope.launch { launch { scale.animateTo(1f) }; launch { ox.animateTo(0f) }; launch { oy.animateTo(0f) } }; zoomed = null; return@detectTapGestures }
                                    // 누른 곳이 3×4 칸 중 몇 월인지
                                    val fx = (p.x / wPx - img.left) / (img.right - img.left)
                                    val fy = (p.y / hPx - img.top) / (img.bottom - img.top)
                                    if (fx !in 0f..1f || fy !in 0f..1f) return@detectTapGestures
                                    val col = (fx * 3).toInt().coerceIn(0, 2)
                                    val row = (fy * 4).toInt().coerceIn(0, 3)
                                    val cw = (img.right - img.left) / 3 * wPx
                                    val ch = (img.bottom - img.top) / 4 * hPx
                                    val cx = img.left * wPx + cw * (col + 0.5f)
                                    val cy = img.top * hPx + ch * (row + 0.5f)
                                    val s = minOf(wPx / cw, hPx / ch) * 0.95f
                                    zoomed = row * 3 + col + 1
                                    scope.launch {
                                        launch { scale.animateTo(s) }
                                        launch { ox.animateTo((wPx / 2 - cx) * s) }
                                        launch { oy.animateTo((hPx / 2 - cy) * s) }
                                    }
                                },
                            )
                        }
                        .pointerInput(img) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                scope.launch {
                                    scale.snapTo((scale.value * zoom).coerceIn(1f, 8f))
                                    ox.snapTo(ox.value + pan.x)
                                    oy.snapTo(oy.value + pan.y)
                                }
                            }
                        }
                        .graphicsLayer { scaleX = scale.value; scaleY = scale.value; translationX = ox.value; translationY = oy.value },
                ) {
                    AsyncImage(File(img.file), "${y}년 달력", contentScale = ContentScale.FillBounds, modifier = Modifier.fillMaxSize())
                }
            }
            zoomed?.let { m ->
                VGap(6.dp)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Pill("${m}월 달력 열기", { onMonth(YearMonth.of(y, m)) }, primary = true)
                    Pill("전체 보기", { scope.launch { launch { scale.animateTo(1f) }; launch { ox.animateTo(0f) }; launch { oy.animateTo(0f) } }; zoomed = null })
                }
            }
            VGap(10.dp)
            Panel(modifier = Modifier.fillMaxWidth()) {
                SettingRow("달을 누르면 그 달 확대", null) { Toggle(data.calendar.zoomOnTap) { on -> onCalendar { it.copy(zoomOnTap = on) } } }
                Hint("두 손가락으로 직접 확대할 수도 있어요. 두 번 누르면 처음 크기로.")
                SettingRow("그림·12달 칸 맞추기", "고치기", { onYearImage(y) })
            }
        }
        VGap(24.dp)
    }
}

// ======================= 달력 그림 맞추기 =======================

/**
 * 받은 달력 그림을 넣고, 날짜 칸이 어디 있는지 맞춘다.
 * year = true면 1년 한 장(12달 칸 3×4)을 맞춘다.
 */
@Composable
fun CalImageScreen(
    title: String,
    ym: YearMonth,
    year: Boolean,
    current: CalImage?,
    pickFromPhone: (onPicked: (String) -> Unit) -> Unit,
    galleryFiles: List<String>,
    onBack: () -> Unit,
    onSave: (CalImage?) -> Unit,
) {
    var img by remember { mutableStateOf(current) }
    var galleryOpen by remember { mutableStateOf(false) }
    val today = rememberToday()
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 12.dp)) {
        TopBar(title, onBack = rememberLeave(img != current, { onSave(img) }, onBack)) { Pill("저장", { onSave(img) }, primary = true) }
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Pill(if (img == null) "폰에서 그림 고르기" else "다른 그림", { pickFromPhone { p -> img = (img ?: CalImage(file = p)).copy(file = p) } }, primary = img == null)
                Pill("앱에 있는 파일", { galleryOpen = true })
                if (img != null) Pill("빼기", { img = null }, danger = true)
            }
            val cur = img
            if (cur == null) {
                Hint(if (year) "12달이 한 장에 있는 달력 그림을 넣으면, 달을 눌러 크게 볼 수 있어요." else "받은 달력 그림을 넣고, 날짜 칸 위치를 맞추면 그 위에 일정·D-day가 표시돼요.")
            } else {
                VGap(8.dp)
                GridAdjuster(cur, ym, year) { img = it }
                VGap(8.dp)
                Panel(modifier = Modifier.fillMaxWidth()) {
                    SectionLabel(if (year) "12달이 있는 부분" else "날짜 칸이 있는 부분")
                    Hint("네 모서리 동그라미를 끌어 날짜 칸에 맞춰요. 가운데 동그라미를 끌면 전체가 옮겨져요. 조금씩은 아래 막대로.")
                    Adjust("왼쪽", cur.left) { img = cur.copy(left = it.coerceAtMost(cur.right - 0.05f)) }
                    Adjust("위", cur.top) { img = cur.copy(top = it.coerceAtMost(cur.bottom - 0.05f)) }
                    Adjust("오른쪽", cur.right) { img = cur.copy(right = it.coerceAtLeast(cur.left + 0.05f)) }
                    Adjust("아래", cur.bottom) { img = cur.copy(bottom = it.coerceAtLeast(cur.top + 0.05f)) }
                    if (!year) {
                        SectionLabel("그림 달력이 무슨 요일부터 시작해요?")
                        ChipRow {
                            Chip("일요일", !cur.mondayFirst, { img = cur.copy(mondayFirst = false) })
                            Chip("월요일", cur.mondayFirst, { img = cur.copy(mondayFirst = true) })
                        }
                        SectionLabel("줄 수")
                        ChipRow {
                            Chip("자동 (${CalLogic.rows(ym, cur.copy(rows = 0))}줄)", cur.rows == 0, { img = cur.copy(rows = 0) })
                            (4..6).forEach { n -> Chip("${n}줄", cur.rows == n, { img = cur.copy(rows = n) }) }
                        }
                    }
                }
                if (!year) {
                    VGap(8.dp)
                    Panel(modifier = Modifier.fillMaxWidth()) {
                        SectionLabel("보이는 방법")
                        Radio(cur.mode == CalImageMode.AS_IS, "그대로", "그림은 그대로, 일정·D-day만 칸에 작게 표시") { img = cur.copy(mode = CalImageMode.AS_IS) }
                        Radio(cur.mode == CalImageMode.COVER, "숫자 위에 덮기", "그림의 숫자가 안 맞으면 앱 숫자로 덮어요") { img = cur.copy(mode = CalImageMode.COVER) }
                        Radio(cur.mode == CalImageMode.BG_ONLY, "그림만 배경으로", "칸 맞추기 없이, 앱 달력 뒤에 깔아요") { img = cur.copy(mode = CalImageMode.BG_ONLY) }
                    }
                    VGap(8.dp)
                    Panel(modifier = Modifier.fillMaxWidth()) {
                        SectionLabel("미리보기")
                        ImageMonth(com.ung6.ddaymuseum.data.AppData(), ym, cur, null, today) {}
                    }
                }
                Hint("그림 속 글자를 자동으로 읽어서 칸을 찾는 기능은 없어요. 직접 맞춰 주세요.")
            }
            VGap(24.dp)
        }
    }
    if (galleryOpen) GalleryPickDialog(galleryFiles, onDismiss = { galleryOpen = false }) { p -> img = (img ?: CalImage(file = p)).copy(file = p); galleryOpen = false }
}

@Composable
private fun Adjust(label: String, v: Float, onChange: (Float) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = Size.sub, color = Ink.sub, modifier = Modifier.width(56.dp))
        Slider(v, onChange, valueRange = 0f..1f, modifier = Modifier.weight(1f), colors = SliderDefaults.colors(thumbColor = Ink.text, activeTrackColor = Ink.text, inactiveTrackColor = Ink.chip))
    }
}

/** 그림 위에 칸 선을 그리고, 모서리 두 개를 끌어서 맞춘다. */
@Composable
private fun GridAdjuster(img: CalImage, ym: YearMonth, year: Boolean, onChange: (CalImage) -> Unit) {
    val imgSize = remember(img.file) { imageSize(img.file) } ?: (3 to 4)
    val latest by rememberUpdatedState(img)
    val cols = if (year) 3 else 7
    val rows = if (year) 4 else CalLogic.rows(ym, img)
    val line = Ink.accent
    BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(imgSize.first.toFloat() / imgSize.second).clip(RoundedCornerShape(8.dp))) {
        val wPx = constraints.maxWidth.toFloat()
        val hPx = constraints.maxHeight.toFloat()
        AsyncImage(File(img.file), "달력 그림", contentScale = ContentScale.FillBounds, modifier = Modifier.fillMaxSize())
        Box(
            Modifier
                .fillMaxSize()
                .drawWithContent {
                    drawContent()
                    val l = img.left * size.width; val t = img.top * size.height
                    val r = img.right * size.width; val b = img.bottom * size.height
                    for (i in 0..cols) { val x = l + (r - l) * i / cols; drawLine(line, Offset(x, t), Offset(x, b), 2f) }
                    for (j in 0..rows) { val yy = t + (b - t) * j / rows; drawLine(line, Offset(l, yy), Offset(r, yy), 2f) }
                    val dot = 11.dp.toPx()
                    listOf(Offset(l, t), Offset(r, t), Offset(l, b), Offset(r, b), Offset((l + r) / 2, (t + b) / 2)).forEach { o ->
                        drawCircle(Color.Black.copy(alpha = 0.45f), dot + 2.dp.toPx(), o)
                        drawCircle(Color.White, dot, o)
                        drawCircle(line, dot * 0.62f, o)
                    }
                }
                .pointerInput(img.file) {
                    // 동그라미를 잡았을 때만 움직인다. 다른 곳을 밀면 화면이 그냥 스크롤된다.
                    val reach = 32.dp.toPx()
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val c0 = latest
                        fun at(x: Float, y: Float) = (Offset(x * wPx, y * hPx) - down.position).getDistance()
                        val hit = listOf(
                            1 to at(c0.left, c0.top), 2 to at(c0.right, c0.top), 3 to at(c0.left, c0.bottom), 4 to at(c0.right, c0.bottom),
                            5 to at((c0.left + c0.right) / 2, (c0.top + c0.bottom) / 2),
                        ).minBy { it.second }.takeIf { it.second < reach }?.first ?: return@awaitEachGesture
                        down.consume()
                        drag(down.id) { ch ->
                            val d = ch.positionChange()
                            ch.consume()
                            val c = latest
                            val dx = d.x / wPx; val dy = d.y / hPx
                            if (hit == 5) {
                                val mx = dx.coerceIn(-c.left, 1f - c.right); val my = dy.coerceIn(-c.top, 1f - c.bottom)
                                onChange(c.copy(left = c.left + mx, right = c.right + mx, top = c.top + my, bottom = c.bottom + my))
                            } else {
                                var n = c
                                n = if (hit == 1 || hit == 3) n.copy(left = (c.left + dx).coerceIn(0f, c.right - 0.05f)) else n.copy(right = (c.right + dx).coerceIn(c.left + 0.05f, 1f))
                                n = if (hit == 1 || hit == 2) n.copy(top = (c.top + dy).coerceIn(0f, c.bottom - 0.05f)) else n.copy(bottom = (c.bottom + dy).coerceIn(c.top + 0.05f, 1f))
                                onChange(n)
                            }
                        }
                    }
                },
        )
    }
}

// ======================= 일정 추가·고치기 =======================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EventEditScreen(
    initial: CalEvent,
    isNew: Boolean,
    data: AppData,
    onBack: () -> Unit,
    onSave: (CalEvent, asDDay: Boolean, showInTab: Boolean, CountMode) -> Unit,
    onDelete: () -> Unit,
) {
    var e by remember { mutableStateOf(initial) }
    val linked = data.ddays.find { it.id == initial.ddayId }
    var asDDay by remember { mutableStateOf(linked != null) }
    var showInTab by remember { mutableStateOf(linked?.hidden == false) }
    var mode by remember { mutableStateOf(linked?.countMode ?: CountMode.BASIC) }
    var pick by remember { mutableStateOf<String?>(null) }
    var confirm by remember { mutableStateOf(false) }
    val today = rememberToday()
    val blocked = com.ung6.ddaymuseum.ui.rememberNotifyBlocked()
    val save = { onSave(e.copy(name = e.name.trim().ifEmpty { "일정" }), asDDay, showInTab, mode) }
    val leave = rememberLeave(e != initial || asDDay != (linked != null) || (linked != null && (mode != linked.countMode || showInTab == linked.hidden)), save, onBack)

    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 12.dp)) {
        TopBar(if (isNew) "일정 추가" else "일정 고치기", onBack = leave) {
            Pill("저장", save, primary = true)
        }
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Panel(modifier = Modifier.fillMaxWidth()) {
                SectionLabel("이름")
                Input(e.name, { e = e.copy(name = it) }, "예: 친구 생일")
                VGap(6.dp)
                SectionLabel("색")
                ChipRow {
                    eventColors.forEach { c ->
                        Box(Modifier.size(48.dp).clickable(role = Role.RadioButton, onClickLabel = "색 $c") { e = e.copy(color = c) }, contentAlignment = Alignment.Center) {
                            Box(Modifier.size(30.dp).clip(CircleShape).background(parseColor(c)).border(if (e.color == c) 3.dp else 1.dp, if (e.color == c) Ink.accent else Ink.faint, CircleShape))
                        }
                    }
                }
                SectionLabel("스티커 (날짜 칸에 붙는 그림 글자, 하나만)")
                ChipRow {
                    listOf("", "🎂", "✈️", "📚", "💖", "⭐", "🎮", "🎁", "🏥").forEach { s ->
                        Chip(if (s.isEmpty()) "없음" else s, e.sticker == s, { e = e.copy(sticker = s) })
                    }
                }
            }
            VGap(10.dp)
            Panel(modifier = Modifier.fillMaxWidth()) {
                SettingRow("날짜", DDayCalc.dateText(LocalDate.parse(e.date)), { pick = "date" })
                SettingRow("하루 종일", null) { Toggle(e.time == null) { e = e.copy(time = if (it) null else "09:00") } }
                e.time?.let { SettingRow("시간", it, { pick = "time" }) }
                SectionLabel("반복")
                ChipRow { Repeat.entries.forEach { r -> Chip(repeatLabel(r), e.repeat == r, { e = e.copy(repeat = r) }) } }
                SectionLabel("알림")
                ChipRow {
                    listOf(null to "없음", 0 to "그때", 10 to "10분 전", 60 to "1시간 전", 1440 to "하루 전").forEach { (m, l) ->
                        Chip(l, e.remindMin == m, { e = e.copy(remindMin = m) })
                    }
                }
                if (e.remindMin != null && blocked) Text("폰에서 이 앱의 알림이 막혀 있어요. 설정 → 알림에서 켜 주세요.", fontSize = Size.sub, color = Ink.danger)
                if (e.remindMin != null && e.time == null) Hint("하루 종일 일정은 그날 오전 9시를 기준으로 알려요.")
                SectionLabel("메모")
                Input(e.memo, { e = e.copy(memo = it) }, "예: 집 챙기기, 버스 시간 확인", singleLine = false)
            }
            VGap(10.dp)
            Panel(modifier = Modifier.fillMaxWidth()) {
                SettingRow("D-day로 보기", null) { Toggle(asDDay) { asDDay = it; if (it && isNew) showInTab = true } }
                Hint("켜면 달력 칸과 일정에 D-2처럼 남은 날이 나와요.")
                if (asDDay) {
                    SettingRow("D-day 목록과 홈에도 보이기", null) { Toggle(showInTab) { showInTab = it } }
                    Hint(if (showInTab) "D-day 목록과 홈에도 나와요. 꾸미기도 할 수 있어요." else "달력에서만 보여요.")
                    SectionLabel("세는 방식")
                    ChipRow { CountMode.entries.forEach { m -> Chip(countModeLabel(m), mode == m, { mode = m }) } }
                    val sample = DDayCalc.view(com.ung6.ddaymuseum.data.DDay("p", e.name.ifBlank { "일정" }, e.date, countMode = mode, repeat = e.repeat), today)
                    Text("지금: ${sample.label}", fontSize = Size.body18, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
                }
            }
            if (!isNew) {
                VGap(10.dp)
                Pill("일정 지우기", { confirm = true }, danger = true)
            }
            VGap(32.dp)
        }
    }
    when (pick) {
        "date" -> {
            val state = rememberDatePickerState(initialSelectedDateMillis = LocalDate.parse(e.date).atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli())
            DatePickerDialog(
                onDismissRequest = { pick = null },
                confirmButton = {
                    TextButton({
                        state.selectedDateMillis?.let { ms -> e = e.copy(date = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate().toString()) }
                        pick = null
                    }) { Text("확인", fontSize = Size.body) }
                },
                dismissButton = { TextButton({ pick = null }) { Text("취소", fontSize = Size.body) } },
            ) { DatePicker(state) }
        }
        "time" -> TimeDialog(e.time ?: "09:00", { e = e.copy(time = it) }) { pick = null }
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("'${e.name}' 일정을 지울까요?", fontSize = Size.body18) },
            text = { Text(if (linked != null) "이어 둔 D-day도 같이 지워져요." else "되돌릴 수 없어요.", fontSize = Size.sub) },
            confirmButton = { TextButton({ confirm = false; onDelete() }) { Text("지우기", color = Ink.danger, fontSize = Size.body) } },
            dismissButton = { TextButton({ confirm = false }) { Text("취소", fontSize = Size.body) } },
        )
    }
}
