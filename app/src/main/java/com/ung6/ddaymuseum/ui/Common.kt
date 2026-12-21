package com.ung6.ddaymuseum.ui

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
            .background(Ink.panel(pa))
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
                        else -> Ink.chip
                    },
                )
                .then(if (outlined && !selected) Modifier.borderPill() else Modifier)
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text, fontSize = Size.sub, color = if (selected) Color(0xFF111111) else Ink.text, maxLines = 1)
        }
    }
}

private fun Modifier.borderPill() = this.border(1.dp, Ink.faint, RoundedCornerShape(50))

/** 알약 버튼: 높이 40dp, 누르는 곳 48dp. */
@Composable
fun Pill(
    text: String,
    onClick: () -> Unit,
    primary: Boolean = false,
    danger: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier
            .heightIn(min = 48.dp)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .height(40.dp)
                .clip(RoundedCornerShape(50))
                .background(if (primary) Ink.chipOn else Ink.chip)
                .padding(horizontal = 18.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text,
                fontSize = Size.body,
                fontWeight = FontWeight.SemiBold,
                color = when {
                    primary -> Color(0xFF111111)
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
        color = if (light) Color(0xFF111111) else Ink.text,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (light) Color(0xD9FFFFFF) else Ink.chip)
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
        else if (value != null) Text("$value ›", fontSize = Size.sub, color = Ink.sub, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 12.dp))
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

enum class Icon { HOME, BACK, PLUS, GEAR, HOURGLASS, CALENDAR, MUSEUM, FRAME, HANDLE, CHECK }

@Composable
fun IconButton(icon: Icon, label: String, onClick: () -> Unit, tint: Color = Ink.text) {
    Box(
        Modifier
            .size(48.dp)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick),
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
