package com.ung6.ddaymuseum.ui

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size as GSize
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** 칸: 검은 반투명 바탕 + 둥근 모서리 (B 어두운 유리). */
@Composable
fun Panel(
    modifier: Modifier = Modifier,
    pa: Float = 0.28f,
    radius: Dp = 12.dp,
    padding: Dp = 14.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .clip(RoundedCornerShape(radius))
            .background(Ink.panel(maxOf(pa, LocalPanelFloor.current)))
            .padding(padding),
        content = content,
    )
}

/** 위 막대: 왼쪽 홈·뒤로 아이콘, 제목 20sp, 오른쪽 동작. */
@Composable
fun TopBar(
    title: String,
    onBack: (() -> Unit)? = null,
    onHome: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(56.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        when {
            onBack != null -> IconButton(Icon.BACK, "뒤로", onBack)
            onHome != null -> IconButton(Icon.HOME, "홈", onHome)
        }
        Text(
            title,
            fontSize = Size.title,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .padding(start = 4.dp)
                .weight(1f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        actions()
    }
}

/** 칩: 보이는 높이 36dp, 누르는 곳은 48dp. */
@Composable
fun Chip(text: String, selected: Boolean, onClick: () -> Unit, outlined: Boolean = false) {
    Box(
        Modifier
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .height(36.dp)
                .clip(RoundedCornerShape(50))
                .background(
                    when {
                        selected -> Ink.chipOn
                        outlined -> Color.Transparent
                        else -> chipGround()
                    },
                )
                .then(if (outlined && !selected) Modifier.borderPill() else Modifier)
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text, fontSize = Size.sub, color = if (selected) Ink.onChipOn else Ink.text, maxLines = 1)
        }
    }
}

private fun Modifier.borderPill() = this.border(1.dp, Ink.faint, RoundedCornerShape(50))

/** 밝은 사진 위 칸에서는 버튼 바탕을 어둡게 해서 글씨가 읽히게 한다. */
@Composable
private fun chipGround() = if (LocalPanelFloor.current > 0f) Color.Black.copy(alpha = 0.4f) else Ink.chip

/** 알약 버튼: 높이 40dp, 누르는 곳 48dp. */
@Composable
fun Pill(
    text: String,
    onClick: () -> Unit,
    primary: Boolean = false,
    danger: Boolean = false,
    modifier: Modifier = Modifier,
    /** 주어진 폭을 꽉 채운다. */
    wide: Boolean = false,
) {
    Box(
        modifier
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .then(if (wide) Modifier.fillMaxWidth() else Modifier)
                .height(40.dp)
                .clip(RoundedCornerShape(50))
                .background(if (primary) Ink.chipOn else chipGround())
                .padding(horizontal = 18.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text,
                fontSize = Size.body,
                fontWeight = FontWeight.SemiBold,
                color = when {
                    primary -> Ink.onChipOn
                    danger -> Ink.danger
                    else -> Ink.text
                },
            )
        }
    }
}

/** 배지: 12sp 조금 굵게. 색 딱지에만 쓴다. */
@Composable
fun Badge(text: String, light: Boolean = true) {
    Text(
        text,
        fontSize = Size.badge,
        fontWeight = FontWeight.SemiBold,
        color = if (light) Ink.onChipOn else Ink.text,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (light) Ink.chipOn else Ink.chip)
            .padding(horizontal = 7.dp, vertical = 1.dp),
    )
}

/** 설정 줄: 왼쪽 이름 16sp, 오른쪽 값 14sp ›. */
@Composable
fun SettingRow(label: String, value: String? = null, onClick: (() -> Unit)? = null, trailing: (@Composable () -> Unit)? = null) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, fontSize = Size.body, modifier = Modifier.weight(1f))
        if (trailing != null) trailing()
        else if (value != null) Text(if (onClick != null) "$value ›" else value, fontSize = Size.sub, color = Ink.sub, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 12.dp))
    }
}

@Composable
fun Toggle(checked: Boolean, onChange: (Boolean) -> Unit) {
    Switch(
        checked = checked,
        onCheckedChange = onChange,
        colors = SwitchDefaults.colors(checkedTrackColor = Ink.accent, uncheckedTrackColor = Ink.chip),
    )
}

@Composable
fun SectionLabel(text: String) {
    Text(text, fontSize = Size.sub, color = Ink.sub, modifier = Modifier.padding(bottom = 4.dp))
}

@Composable
fun VGap(h: Dp) = Spacer(Modifier.height(h))

@Composable
fun HGap(w: Dp) = Spacer(Modifier.width(w))

/** 칸들 사이 기본 간격으로 세로로 쌓는다. */
@Composable
fun Stack(modifier: Modifier = Modifier, gap: Dp = 12.dp, content: @Composable ColumnScope.() -> Unit) =
    Column(modifier, verticalArrangement = Arrangement.spacedBy(gap), content = content)

// ---------- 아이콘 (에디터와 같은 선 아이콘) ----------

enum class Icon { HOME, BACK, NEXT, PLUS, GEAR, HOURGLASS, CALENDAR, MUSEUM, FRAME, HANDLE, CHECK, GRID, PLAY, CLOSE, BRUSH, SEARCH, EXPAND }

@Composable
fun IconButton(icon: Icon, label: String, onClick: () -> Unit, tint: Color = Ink.text) {
    Box(
        Modifier
            .size(48.dp)
            .semantics { contentDescription = label }
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        LineIcon(icon, tint, 24.dp)
    }
}

@Composable
fun LineIcon(icon: Icon, tint: Color, size: Dp) {
    Canvas(Modifier.size(size)) {
        val s = this.size.minDimension
        val st = Stroke(width = s * 0.075f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun p(x: Float, y: Float) = Offset(x * s, y * s)
        fun line(a: Offset, b: Offset) = drawLine(tint, a, b, st.width, StrokeCap.Round)
        when (icon) {
            Icon.HOME -> path(tint, st) { moveTo(.15f, .48f); lineTo(.5f, .18f); lineTo(.85f, .48f); moveTo(.25f, .4f); lineTo(.25f, .84f); lineTo(.75f, .84f); lineTo(.75f, .4f) }
            Icon.BACK -> path(tint, st) { moveTo(.62f, .18f); lineTo(.3f, .5f); lineTo(.62f, .82f) }
            Icon.NEXT -> path(tint, st) { moveTo(.38f, .18f); lineTo(.7f, .5f); lineTo(.38f, .82f) }
            Icon.GRID -> for (gx in listOf(.18f, .54f)) for (gy in listOf(.18f, .54f)) drawRoundRect(tint, p(gx, gy), GSize(s * .28f, s * .28f), CornerRadius(s * .05f), style = st)
            Icon.PLAY -> path(tint, st) { moveTo(.34f, .2f); lineTo(.8f, .5f); lineTo(.34f, .8f); close() }
            Icon.CLOSE -> { line(p(.24f, .24f), p(.76f, .76f)); line(p(.76f, .24f), p(.24f, .76f)) }
            Icon.BRUSH -> {
                path(tint, st) { moveTo(.86f, .14f); lineTo(.46f, .54f); moveTo(.86f, .14f); lineTo(.6f, .62f); lineTo(.46f, .54f) }
                path(tint, st) { moveTo(.42f, .56f); lineTo(.26f, .62f); lineTo(.22f, .78f); lineTo(.12f, .86f); lineTo(.4f, .86f); lineTo(.52f, .76f); lineTo(.52f, .64f) }
            }
            Icon.SEARCH -> { drawCircle(tint, s * .26f, p(.43f, .43f), style = st); line(p(.63f, .63f), p(.84f, .84f)) }
            Icon.EXPAND -> path(tint, st) {
                moveTo(.18f, .38f); lineTo(.18f, .18f); lineTo(.38f, .18f); moveTo(.62f, .18f); lineTo(.82f, .18f); lineTo(.82f, .38f)
                moveTo(.82f, .62f); lineTo(.82f, .82f); lineTo(.62f, .82f); moveTo(.38f, .82f); lineTo(.18f, .82f); lineTo(.18f, .62f)
            }
            Icon.PLUS -> { line(p(.5f, .18f), p(.5f, .82f)); line(p(.18f, .5f), p(.82f, .5f)) }
            Icon.CHECK -> path(tint, st) { moveTo(.2f, .52f); lineTo(.42f, .74f); lineTo(.82f, .28f) }
            Icon.HANDLE -> { for (y in listOf(.36f, .5f, .64f)) line(p(.25f, y), p(.75f, y)) }
            Icon.GEAR -> {
                drawCircle(tint, s * .13f, center, style = st)
                drawCircle(tint, s * .3f, center, style = st)
                for (i in 0 until 8) {
                    val a = Math.toRadians(i * 45.0)
                    val c = Math.cos(a).toFloat(); val sn = Math.sin(a).toFloat()
                    line(Offset(center.x + c * s * .3f, center.y + sn * s * .3f), Offset(center.x + c * s * .42f, center.y + sn * s * .42f))
                }
            }
            Icon.HOURGLASS -> path(tint, st) {
                moveTo(.25f, .14f); lineTo(.75f, .14f); moveTo(.25f, .86f); lineTo(.75f, .86f)
                moveTo(.3f, .14f); lineTo(.3f, .3f); lineTo(.5f, .5f); lineTo(.3f, .7f); lineTo(.3f, .86f)
                moveTo(.7f, .14f); lineTo(.7f, .3f); lineTo(.5f, .5f); lineTo(.7f, .7f); lineTo(.7f, .86f)
            }
            Icon.CALENDAR -> {
                drawRoundRect(tint, p(.14f, .22f), GSize(s * .72f, s * .64f), CornerRadius(s * .08f), style = st)
                line(p(.14f, .42f), p(.86f, .42f)); line(p(.34f, .12f), p(.34f, .3f)); line(p(.66f, .12f), p(.66f, .3f))
            }
            Icon.MUSEUM -> path(tint, st) {
                moveTo(.12f, .36f); lineTo(.5f, .14f); lineTo(.88f, .36f); close()
                moveTo(.12f, .86f); lineTo(.88f, .86f); moveTo(.18f, .76f); lineTo(.82f, .76f)
                moveTo(.26f, .44f); lineTo(.26f, .72f); moveTo(.42f, .44f); lineTo(.42f, .72f)
                moveTo(.58f, .44f); lineTo(.58f, .72f); moveTo(.74f, .44f); lineTo(.74f, .72f)
            }
            Icon.FRAME -> {
                drawRoundRect(tint, p(.12f, .18f), GSize(s * .76f, s * .64f), CornerRadius(s * .06f), style = st)
                drawCircle(tint, s * .07f, p(.36f, .38f), style = st)
                path(tint, st) { moveTo(.14f, .74f); lineTo(.4f, .54f); lineTo(.58f, .68f); lineTo(.7f, .58f); lineTo(.86f, .72f) }
            }
        }
    }
}

/** 0~1 좌표로 그린 선을 아이콘 크기에 맞춰 그린다. */
private class UnitPath(val s: Float) {
    val path = Path()
    fun moveTo(x: Float, y: Float) = path.moveTo(x * s, y * s)
    fun lineTo(x: Float, y: Float) = path.lineTo(x * s, y * s)
    fun close() = path.close()
}

private fun DrawScope.path(tint: Color, st: Stroke, build: UnitPath.() -> Unit) {
    val u = UnitPath(size.minDimension).apply(build)
    drawPath(u.path, tint, style = st)
}

/** 여러 개 중 하나 고르기(탭처럼). */
@Composable
fun Segmented(labels: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Ink.chip)
            .padding(4.dp),
    ) {
        labels.forEachIndexed { i, l ->
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(if (i == selected) Ink.chipOn else Color.Transparent)
                    .clickable(role = Role.Tab) { onSelect(i) },
                contentAlignment = Alignment.Center,
            ) {
                Text(l, fontSize = Size.body, fontWeight = if (i == selected) FontWeight.SemiBold else FontWeight.Normal, color = if (i == selected) Ink.onChipOn else Ink.text, maxLines = 1)
            }
        }
    }
}

/** 칩을 가로로 늘어놓고 넘치면 옆으로 민다. */
@Composable
fun ChipRow(content: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) { content() }
}

@Composable
fun inputColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Ink.accent,
    unfocusedBorderColor = Ink.faint,
    cursorColor = Ink.text,
    focusedTextColor = Ink.text,
    unfocusedTextColor = Ink.text,
)

/** 한 줄 입력칸. */
@Composable
fun Input(value: String, onChange: (String) -> Unit, hint: String, modifier: Modifier = Modifier, number: Boolean = false, singleLine: Boolean = true) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        placeholder = { Text(hint, fontSize = Size.body, color = Ink.faint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        singleLine = singleLine,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done, keyboardType = if (number) KeyboardType.Number else KeyboardType.Text),
        textStyle = TextStyle(fontSize = Size.body, color = Ink.text),
        colors = inputColors(),
        modifier = modifier.fillMaxWidth(),
    )
}

/** 작은 안내 글. */
@Composable
fun Hint(text: String, modifier: Modifier = Modifier) {
    Text(text, fontSize = Size.sub, color = Ink.sub, modifier = modifier.padding(vertical = 4.dp))
}
