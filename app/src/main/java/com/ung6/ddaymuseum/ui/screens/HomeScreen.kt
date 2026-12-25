package com.ung6.ddaymuseum.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.ung6.ddaymuseum.data.AppData
import com.ung6.ddaymuseum.data.DDay
import com.ung6.ddaymuseum.logic.DDayCalc
import com.ung6.ddaymuseum.ui.BackgroundLayer
import com.ung6.ddaymuseum.ui.Box as Spec
import com.ung6.ddaymuseum.ui.DecoratedDDayText
import com.ung6.ddaymuseum.ui.Fonts
import com.ung6.ddaymuseum.ui.Icon
import com.ung6.ddaymuseum.ui.IconButton
import com.ung6.ddaymuseum.ui.Ink
import com.ung6.ddaymuseum.ui.LayoutSpec
import com.ung6.ddaymuseum.ui.LineIcon
import com.ung6.ddaymuseum.ui.Panel
import com.ung6.ddaymuseum.ui.Pill
import com.ung6.ddaymuseum.ui.Size
import com.ung6.ddaymuseum.ui.VGap
import java.time.LocalDate
import java.time.YearMonth

enum class Tab(val label: String, val icon: Icon, val route: String) {
    DDAY("D-day", Icon.HOURGLASS, "list"),
    CAL("달력", Icon.CALENDAR, "cal"),
    MUS("박물관", Icon.MUSEUM, "mus"),
    GAL("갤러리", Icon.FRAME, "gal"),
}

@Composable
fun HomeScreen(
    data: AppData,
    layout: LayoutSpec,
    playKey: Any,
    onOpen: (String) -> Unit,
    onOpenDDay: (String) -> Unit,
    onAdd: () -> Unit,
) {
    val today = remember { LocalDate.now() }
    val rep = data.ddays.find { it.id == data.representativeId && !it.hidden }
        ?: data.ddays.firstOrNull { !it.hidden }
    var uiHidden by rememberSaveable { mutableStateOf(false) }
    // UI를 숨기면 잠깐 안내를 띄우고, 뒤로가기로도 다시 보이게 한다.
    var hint by remember { mutableStateOf(false) }
    LaunchedEffect(uiHidden) {
        hint = uiHidden
        if (uiHidden) { kotlinx.coroutines.delay(2500); hint = false }
    }
    BackHandler(enabled = uiHidden) { uiHidden = false }

    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) { detectTapGestures(onDoubleTap = { uiHidden = !uiHidden }) },
    ) {
        BackgroundLayer(rep?.decor?.bg ?: com.ung6.ddaymuseum.data.Background())

        AnimatedVisibility(hint, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.align(Alignment.BottomCenter)) {
            Text(
                "배경만 보는 중 · 두 번 누르면 다시 보여요",
                color = Color.White, fontSize = Size.sub,
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(bottom = 32.dp)
                    .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(50))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            )
        }

        AnimatedVisibility(!uiHidden, enter = fadeIn(), exit = fadeOut()) {
            BoxWithConstraints(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                val screenH = constraints.maxHeight
                // 짧은 폰(높이 720dp 미만)에서는 칸을 조금씩 줄여 한 화면에 들어가게 한다.
                val compact = maxHeight < 720.dp
                Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    PercentLayout(
                        specs = listOf(layout.home("top"), layout.home("hero"), layout.home("tabs"), layout.home("list"), layout.home("cal")),
                        screenH = screenH,
                    ) {
                        // 위 막대: 시계 없이 톱니바퀴 설정 버튼만
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            IconButton(Icon.GEAR, "설정", { onOpen("settings") }, tint = Ink.onPanel(layout.home("top").tc))
                        }
                        // 칸마다 Box로 감싸서, 비어 있는 칸이 있어도 순서(=배치)가 밀리지 않게 한다.
                        Box { Hero(rep, data, layout.home("hero"), today, playKey, onOpenDDay, onAdd, compact) }
                        Box { TabsCard(layout.home("tabs"), onOpen) }
                        Box { UpcomingList(data, rep, layout.home("list"), today, onOpenDDay, compact) }
                        Box { MiniCalendar(data, layout.home("cal"), today, compact) { onOpen("cal") } }
                    }
                }
            }
        }
    }
}

/**
 * layout.json의 x·y·w(화면 퍼센트)대로 칸을 놓는다.
 * - 빈 칸(높이 0)은 건너뛰고, 다음 칸이 그 자리로 올라온다.
 * - 폰이 짧아 아래가 넘치면 칸 사이를 줄여 화면 안에 맞춘다(겹치지 않게).
 * - 그래도 넘치면 그때만 스크롤된다.
 */
@Composable
private fun PercentLayout(specs: List<Spec>, screenH: Int, content: @Composable () -> Unit) {
    Layout(content) { measurables, constraints ->
        val w = constraints.maxWidth
        val gap = 10.dp.roundToPx()
        val bottomPad = 12.dp.roundToPx()
        val ps = measurables.mapIndexed { i, m ->
            val s = specs[i]
            val cw = (w * s.w / 100f).toInt()
            if (!s.show) null else m.measure(Constraints(minWidth = cw, maxWidth = cw))
        }
        val idx = ps.indices.filter { ps[it] != null && ps[it]!!.height > 0 }
        // 원하는 위치: 빈 칸이 있으면 그 칸의 자리를 다음 칸이 물려받는다.
        val want = IntArray(ps.size)
        var carry = Int.MAX_VALUE
        ps.indices.forEach { i ->
            val y = (screenH * specs[i].y / 100f).toInt()
            if (i in idx) { want[i] = minOf(y, carry); carry = Int.MAX_VALUE } else carry = minOf(carry, y)
        }
        val top = IntArray(ps.size)
        // 뒤에서부터: 화면 아래를 넘지 않게 끌어올린다.
        var limit = screenH - bottomPad
        idx.reversed().forEach { i ->
            top[i] = minOf(want[i], limit - ps[i]!!.height)
            limit = top[i] - gap
        }
        // 앞에서부터: 위 칸과 겹치지 않게 밀어 내린다(넘치면 스크롤).
        var prevBottom = 0
        idx.forEachIndexed { k, i ->
            top[i] = maxOf(top[i], if (k == 0) 0 else prevBottom + gap)
            prevBottom = top[i] + ps[i]!!.height
        }
        val height = maxOf(screenH, prevBottom + bottomPad)
        layout(w, height) {
            idx.forEach { i -> ps[i]!!.place((w * specs[i].x / 100f).toInt(), top[i]) }
        }
    }
}

@Composable
private fun Hero(rep: DDay?, data: AppData, spec: Spec, today: LocalDate, playKey: Any, onOpenDDay: (String) -> Unit, onAdd: () -> Unit, compact: Boolean) {
    Panel(pa = spec.pa, radius = spec.r.dp, padding = if (compact) 10.dp else 18.dp, modifier = Modifier.fillMaxWidth()) {
        if (rep == null) {
            Text("나만의 전시실", fontSize = Size.title, fontWeight = FontWeight.Bold, color = Ink.onPanel(spec.tc), modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            VGap(6.dp)
            Text("첫 D-day를 추가해 보세요", fontSize = Size.sub, color = Ink.sub, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            VGap(8.dp)
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Pill("D-day 추가", onAdd, primary = true) }
            return@Panel
        }
        val v = DDayCalc.view(rep, today)
        // C(밝은 종이)에서는 기본 흰 글씨가 안 보이므로 진한 글씨로 바꾼다.
        val t = rep.decor.text.let { if (!Ink.dark && it.color.equals("#FFFFFF", true)) it.copy(color = "#2A2420", shadow = false) else it }
        val family = Fonts.family(t.font.ifEmpty { data.settings.appFont }, data.customFonts)
        Box(
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClickLabel = "D-day 열기") { onOpenDDay(rep.id) },
            contentAlignment = Alignment.Center,
        ) {
            DecoratedDDayText(
                caption = v.caption,
                label = v.label,
                dateText = v.dateText,
                text = t,
                motion = rep.decor.motion,
                family = family,
                playKey = playKey,
                modifier = Modifier.graphicsLayer {
                    translationX = t.offsetX * size.width
                    translationY = t.offsetY * size.height * 3
                },
            )
        }
    }
}

@Composable
private fun TabsCard(spec: Spec, onOpen: (String) -> Unit) {
    Panel(pa = spec.pa, radius = spec.r.dp, padding = 6.dp, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth()) {
            Tab.entries.forEach { tab ->
                Column(
                    Modifier
                        .weight(1f)
                        .heightIn(min = 56.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(role = Role.Tab) { onOpen(tab.route) }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    LineIcon(tab.icon, Ink.onPanel(spec.tc), 24.dp)
                    Text(tab.label, fontSize = Size.sub, color = Ink.onPanel(spec.tc), modifier = Modifier.padding(top = 2.dp))
                }
            }
        }
    }
}

@Composable
private fun UpcomingList(data: AppData, rep: DDay?, spec: Spec, today: LocalDate, onOpenDDay: (String) -> Unit, compact: Boolean) {
    val items = data.ddays
        .filter { !it.hidden && it.id != rep?.id }
        .map { it to DDayCalc.view(it, today) }
        .sortedWith(compareBy({ it.second.isPast }, { kotlin.math.abs(it.second.diff) }))
        .take(if (compact) 2 else 3)
    if (items.isEmpty()) return
    Panel(pa = spec.pa, radius = spec.r.dp, padding = 6.dp, modifier = Modifier.fillMaxWidth()) {
        items.forEach { (d, v) ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = if (compact) 44.dp else 48.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onOpenDDay(d.id) }
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(d.name, fontSize = Size.body, color = Ink.onPanel(spec.tc), modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(v.label, fontSize = Size.body, color = Ink.onPanel(spec.tc), maxLines = 1)
            }
        }
    }
}

/** 이번 달 미니 달력: 오늘은 테두리, D-day가 있는 날에 점. */
@Composable
private fun MiniCalendar(data: AppData, spec: Spec, today: LocalDate, compact: Boolean, onClick: () -> Unit) {
    val ym = YearMonth.from(today)
    val marked = com.ung6.ddaymuseum.logic.CalLogic.ddaysByDay(data, ym).keys + com.ung6.ddaymuseum.logic.CalLogic.eventsByDay(data.events, ym).keys
    val first = ym.atDay(1).dayOfWeek.value % 7 // 일요일 시작
    val days = ym.lengthOfMonth()
    Panel(pa = spec.pa, radius = spec.r.dp, padding = if (compact) 10.dp else 14.dp, modifier = Modifier.fillMaxWidth().clickable(onClickLabel = "달력 열기", onClick = onClick)) {
        Text("${ym.monthValue}월", fontSize = Size.body18, fontWeight = FontWeight.Bold, color = Ink.onPanel(spec.tc))
        VGap(if (compact) 2.dp else 8.dp)
        Row(Modifier.fillMaxWidth()) {
            listOf("일", "월", "화", "수", "목", "금", "토").forEach {
                Text(it, fontSize = Size.sub, color = Ink.onPanel(spec.tc).copy(alpha = 0.7f), modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
            }
        }
        val cells = first + days
        for (week in 0 until (cells + 6) / 7) {
            Row(Modifier.fillMaxWidth().padding(top = 2.dp)) {
                for (dow in 0..6) {
                    val day = week * 7 + dow - first + 1
                    Box(Modifier.weight(1f).heightIn(min = if (compact) 22.dp else 30.dp), contentAlignment = Alignment.Center) {
                        if (day in 1..days) {
                            val isToday = day == today.dayOfMonth
                            Text(
                                "$day",
                                fontSize = Size.sub,
                                color = Ink.onPanel(spec.tc),
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .then(if (isToday) Modifier.border(1.dp, Ink.onPanel(spec.tc), RoundedCornerShape(6.dp)) else Modifier)
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                            if (day in marked) {
                                Box(
                                    Modifier
                                        .align(Alignment.BottomCenter)
                                        .size(4.dp)
                                        .clip(CircleShape)
                                        .graphicsLayer { alpha = 1f }
                                        .border(2.dp, Ink.onPanel(spec.tc), CircleShape),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
