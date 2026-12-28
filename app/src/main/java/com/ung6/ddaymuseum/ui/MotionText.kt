package com.ung6.ddaymuseum.ui

import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ung6.ddaymuseum.data.Appear
import com.ung6.ddaymuseum.data.Idle
import com.ung6.ddaymuseum.data.Motion
import com.ung6.ddaymuseum.data.TextDecor
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/** 기본 속도(기능 상세의 기본값, 초). */
private fun baseSeconds(a: Appear, chars: Int) = when (a) {
    Appear.NONE -> 0f
    Appear.FADE -> 1.2f
    Appear.GLITCH -> 0.7f
    Appear.SHAKE -> 0.4f
    Appear.RISE -> 0.9f
    Appear.ZOOM -> 0.6f
    Appear.BLUR -> 0.6f
    Appear.TYPE -> (0.4f * chars).coerceAtMost(2.4f) // 한 글자씩 0.4초, 길면 2.4초까지
}

/**
 * 꾸민 D-day 글씨: 윗줄(이름까지) + 큰 숫자 + 날짜.
 * 등장 모션은 [playKey]가 바뀔 때(앱을 열거나 홈으로 돌아왔을 때) 한 번만 나온다.
 */
@Composable
fun DecoratedDDayText(
    caption: String,
    label: String,
    dateText: String?,
    text: TextDecor,
    motion: Motion,
    family: FontFamily,
    playKey: Any,
    modifier: Modifier = Modifier,
    captionAlpha: Float = 1f,
) {
    val color = parseColor(text.color)
    val shadow = if (text.shadow) Shadow(Color.Black.copy(alpha = 0.45f), Offset(0f, 3f), 10f) else null
    // 긴 문구·큰 글씨는 화면 폭에 맞게 줄여 한 줄로 보인다(28sp보다 작아지면 두 줄로).
    val measurer = rememberTextMeasurer()
    val maxPx = with(LocalDensity.current) { (LocalConfiguration.current.screenWidthDp.dp - 72.dp).toPx() }
    val fit = remember(label, text.sizeSp, text.bold, text.letterSpacing, family, maxPx) {
        val probe = TextStyle(fontFamily = family, fontSize = text.sizeSp.sp, fontWeight = if (text.bold) FontWeight.Bold else FontWeight.Normal, letterSpacing = text.letterSpacing.sp)
        val wide = measurer.measure(label, probe, softWrap = false, maxLines = 1).size.width
        if (wide <= maxPx) 1f else maxOf(maxPx / wide * 0.98f, minOf(1f, 28f / text.sizeSp))
    }
    val sizeSp = text.sizeSp * fit
    val big = TextStyle(
        fontFamily = family,
        fontSize = sizeSp.sp,
        fontWeight = if (text.bold) FontWeight.Bold else FontWeight.Normal,
        letterSpacing = (text.letterSpacing * fit).sp,
        color = color,
        shadow = shadow,
        textAlign = TextAlign.Center,
        lineHeight = (sizeSp * 1.1f).sp,
    )
    val small = TextStyle(fontFamily = family, color = color, shadow = shadow, textAlign = TextAlign.Center)

    // 등장 진행도 0 → 1
    val p = remember(playKey) { Animatable(if (motion.appear == Appear.NONE) 1f else 0f) }
    val secs = baseSeconds(motion.appear, label.length) / motion.speed.coerceIn(0.25f, 4f)
    LaunchedEffect(playKey, motion) {
        if (motion.appear == Appear.NONE) { p.snapTo(1f); return@LaunchedEffect }
        p.snapTo(0f)
        if (motion.delaySec > 0) delay((motion.delaySec * 1000).toLong())
        p.animateTo(1f, tween((secs * 1000).toInt().coerceAtLeast(1), easing = LinearEasing))
    }

    // 머무는 동안
    // 숨쉬기를 고른 때만 끝없는 애니메이션을 돌린다(배터리).
    val breathe = if (motion.idle == Idle.BREATHE) {
        val inf = rememberInfiniteTransition(label = "idle")
        inf.animateFloat(1f, 1.03f, infiniteRepeatable(tween(1600), RepeatMode.Reverse), label = "b").value
    } else 1f
    var jitter by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(motion.idle) {
        while (motion.idle == Idle.GLITCH) {
            delay(3500L + Random.nextLong(2500))
            repeat(6) { jitter = Random.nextFloat() * 2 - 1; delay(40) }
            jitter = 0f
        }
    }

    val v = p.value
    val ease = 1 - (1 - v) * (1 - v)
    val alpha = when (motion.appear) {
        Appear.FADE, Appear.RISE, Appear.ZOOM, Appear.BLUR -> ease
        Appear.GLITCH -> if (v < 1f) (if (Random.nextFloat() < v) 1f else 0.2f) else 1f
        Appear.SHAKE -> if (v > 0f) 1f else 0f // 나오기 전(기다리는 동안)에는 숨김
        Appear.NONE, Appear.TYPE -> 1f
    }
    val dx = when {
        motion.appear == Appear.SHAKE && v < 1f -> sin(v * PI * 8).toFloat() * (1 - v) * 18f
        motion.appear == Appear.GLITCH && v < 1f -> (Random.nextFloat() * 2 - 1) * 14f * (1 - v)
        else -> 0f
    } + jitter * 8f
    val dy = if (motion.appear == Appear.RISE) (1 - ease) * 60f else 0f
    val scale = (if (motion.appear == Appear.ZOOM) 0.6f + 0.4f * ease else 1f) * (if (motion.idle == Idle.BREATHE && v >= 1f) breathe else 1f)
    val blurDp = if (motion.appear == Appear.BLUR) ((1 - ease) * 16).dp else 0.dp
    val shown = if (motion.appear == Appear.TYPE) label.take((label.length * v).toInt().coerceAtLeast(if (v > 0) 1 else 0)) else label

    Column(
        modifier
            .graphicsLayer {
                this.alpha = alpha
                translationX = dx * density
                translationY = dy * density
                scaleX = scale; scaleY = scale
                rotationZ = text.rotation
            }
            .then(if (blurDp > 0.dp) Modifier.blur(blurDp) else Modifier),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (caption.isNotEmpty()) Text(caption, style = small.copy(fontSize = Size.title, color = color.copy(alpha = captionAlpha)))
        Text(shown, style = big)
        if (dateText != null) Text(dateText, style = small.copy(fontSize = Size.sub, color = color.copy(alpha = 0.85f)))
    }
}
