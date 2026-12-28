package com.ung6.ddaymuseum.ui.screens

import com.ung6.ddaymuseum.ui.rememberToday
import com.ung6.ddaymuseum.ui.Thumb
import com.ung6.ddaymuseum.data.BgType
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.ung6.ddaymuseum.data.AppData
import com.ung6.ddaymuseum.data.DDay
import com.ung6.ddaymuseum.data.SortMode
import com.ung6.ddaymuseum.logic.DDayCalc
import com.ung6.ddaymuseum.ui.Badge
import com.ung6.ddaymuseum.ui.Chip
import com.ung6.ddaymuseum.ui.Icon
import com.ung6.ddaymuseum.ui.IconButton
import com.ung6.ddaymuseum.ui.Ink
import com.ung6.ddaymuseum.ui.LayoutSpec
import com.ung6.ddaymuseum.ui.LineIcon
import com.ung6.ddaymuseum.ui.Panel
import com.ung6.ddaymuseum.ui.Pill
import com.ung6.ddaymuseum.ui.Size
import com.ung6.ddaymuseum.ui.TopBar
import com.ung6.ddaymuseum.ui.VGap
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.roundToInt

private enum class Filter { ALL, PAST, HIDDEN }

@Composable
fun DDayListScreen(
    data: AppData,
    layout: LayoutSpec,
    onHome: () -> Unit,
    onAdd: () -> Unit,
    onOpen: (String) -> Unit,
    onSort: (SortMode) -> Unit,
    onMove: (String, String) -> Unit,
) {
    val today = rememberToday()
    var filter by rememberSaveable { mutableStateOf(Filter.ALL) }
    var sortOpen by remember { mutableStateOf(false) }
    val sort = data.settings.sort
    val views = data.ddays.associate { it.id to DDayCalc.view(it, today) }

    val shown = data.ddays.filter {
        when (filter) {
            Filter.ALL -> !it.hidden
            Filter.PAST -> !it.hidden && views.getValue(it.id).isPast
            Filter.HIDDEN -> it.hidden
        }
    }.let { list ->
        when (sort) {
            SortMode.MANUAL -> list
            SortMode.NEAREST -> list.sortedWith(compareBy({ views.getValue(it.id).isPast }, { abs(views.getValue(it.id).diff) }))
            SortMode.NAME -> list.sortedBy { it.name }
            SortMode.CREATED -> list.sortedByDescending { it.createdAt }
        }
    }
    val hiddenCount = data.ddays.count { it.hidden }
    val listSpec = layout.screen("dday", "dl")

    Column(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp),
    ) {
        TopBar("D-day", onHome = onHome) { IconButton(Icon.PLUS, "D-day 추가", onAdd) }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
            Chip("전체 ${data.ddays.count { !it.hidden }}", filter == Filter.ALL, { filter = Filter.ALL })
            Pad()
            Chip("지난 D-day", filter == Filter.PAST, { filter = Filter.PAST })
            Pad()
            Chip("숨김 $hiddenCount", filter == Filter.HIDDEN, { filter = Filter.HIDDEN })
            Pad()
            Box {
                Chip(sortLabel(sort) + " ▾", false, { sortOpen = true }, outlined = true)
                DropdownMenu(sortOpen, { sortOpen = false }) {
                    SortMode.entries.forEach { m ->
                        DropdownMenuItem(text = { Text(sortLabel(m), fontSize = Size.body) }, onClick = { onSort(m); sortOpen = false })
                    }
                }
            }
        }
        VGap(8.dp)
        if (shown.isEmpty()) {
            Panel(pa = listSpec.pa, radius = listSpec.r.dp, modifier = Modifier.fillMaxWidth()) {
                Text(
                    when (filter) {
                        Filter.ALL -> "아직 D-day가 없어요. 이름과 날짜만 정하면 돼요."
                        Filter.PAST -> "지난 D-day가 없어요."
                        Filter.HIDDEN -> "숨긴 D-day가 없어요."
                    },
                    fontSize = Size.body,
                )
                if (filter == Filter.ALL) {
                    VGap(8.dp)
                    Pill("D-day 추가", onAdd, primary = true)
                }
            }
            return@Column
        }
        ReorderableList(
            items = shown,
            canReorder = sort == SortMode.MANUAL && filter == Filter.ALL,
            onMove = onMove,
            key = { it.id },
        ) { d, handle ->
            DDayRow(d, views.getValue(d.id).label, views.getValue(d.id).dateText, d.id == data.representativeId, listSpec.pa, handle) { onOpen(d.id) }
        }
    }
}

@Composable
private fun Pad() = Box(Modifier.size(6.dp))

private fun sortLabel(m: SortMode) = when (m) {
    SortMode.MANUAL -> "내 순서"
    SortMode.NEAREST -> "가까운 순"
    SortMode.NAME -> "이름순"
    SortMode.CREATED -> "만든 순"
}

@Composable
private fun DDayRow(d: DDay, label: String, date: String, isRep: Boolean, pa: Float, handle: Modifier, onClick: () -> Unit) {
    Panel(pa = pa, radius = 12.dp, padding = 0.dp, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 68.dp)
                .clickable(onClick = onClick)
                .padding(end = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (handle != Modifier) Box(handle.size(48.dp), contentAlignment = Alignment.Center) { LineIcon(Icon.HANDLE, Ink.faint, 20.dp) } else Box(Modifier.size(16.dp))
            // 꾸민 배경이 있으면 작은 그림으로 알아보기 쉽게
            val pic = d.decor.bg.takeIf { it.type == BgType.IMAGE || it.type == BgType.GIF || it.type == BgType.VIDEO }?.file
            if (pic != null) { Thumb(pic, "", Modifier.size(48.dp).clip(RoundedCornerShape(8.dp))); Box(Modifier.size(12.dp)) }
            Column(Modifier.weight(1f).padding(vertical = 10.dp)) {
                Text(d.name, fontSize = Size.body18, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (isRep) { Badge("홈"); Box(Modifier.size(6.dp)) }
                    Text(date, fontSize = Size.sub, color = Ink.sub, maxLines = 1)
                }
            }
            Text(label, fontSize = Size.title, fontWeight = FontWeight.Bold, maxLines = 1, modifier = Modifier.padding(start = 8.dp))
        }
    }
}

/** 손잡이를 길게 눌러 끌면 순서가 바뀐다. */
@Composable
fun <T> ReorderableList(
    items: List<T>,
    canReorder: Boolean,
    onMove: (String, String) -> Unit,
    key: (T) -> String,
    footer: @Composable () -> Unit = {},
    row: @Composable (T, Modifier) -> Unit,
) {
    var dragId by remember { mutableStateOf<String?>(null) }
    var dragY by remember { mutableFloatStateOf(0f) }
    var rowH by remember { mutableIntStateOf(1) }
    val gap = 10.dp
    // 많이 모여도 느려지지 않게 보이는 줄만 그린다.
    LazyColumn(Modifier.fillMaxSize()) {
        itemsIndexed(items, key = { _, d -> key(d) }) { index, d ->
            val id = key(d)
            val dragging = dragId == id
            val handle = if (!canReorder) Modifier else Modifier.pointerInput(id, items) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { dragId = id; dragY = 0f },
                    onDragEnd = {
                        val step = rowH + gap.toPx()
                        val target = (index + (dragY / step).roundToInt()).coerceIn(0, items.lastIndex)
                        if (target != index) onMove(id, key(items[target]))
                        dragId = null; dragY = 0f
                    },
                    onDragCancel = { dragId = null; dragY = 0f },
                    onDrag = { change, amount -> change.consume(); dragY += amount.y },
                )
            }
            Box(
                Modifier
                    .zIndex(if (dragging) 1f else 0f)
                    .padding(bottom = gap)
                    .onSizeChanged { rowH = it.height }
                    .graphicsLayer {
                        translationY = if (dragging) dragY else 0f
                        scaleX = if (dragging) 1.02f else 1f; scaleY = scaleX
                    }
                    .clip(RoundedCornerShape(12.dp)),
            ) { row(d, handle) }
        }
        item { footer(); VGap(24.dp) }
    }
}
