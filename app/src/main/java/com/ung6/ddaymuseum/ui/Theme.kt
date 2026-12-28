package com.ung6.ddaymuseum.ui

import androidx.compose.ui.text.style.LineBreak
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.ung6.ddaymuseum.R
import com.ung6.ddaymuseum.data.CustomFont
import com.ung6.ddaymuseum.data.FontKeys
import java.io.File

/**
 * 색. B 어두운 유리(앱 기본) / C 스크랩 카드(설정에서 바꿈).
 * dark 값이 바뀌면 이 색을 읽는 화면이 모두 다시 그려진다.
 */
object Ink {
    var dark by mutableStateOf(true)
    val bg get() = if (dark) Color(0xFF16141C) else Color(0xFFF2E9DC)
    val text get() = if (dark) Color(0xFFFFFFFF) else Color(0xFF2A2420)
    val tab get() = if (dark) Color(0xFFF5F5F5) else Color(0xFF2A2420)
    val sub get() = if (dark) Color(0xCCFFFFFF) else Color(0xB32A2420)
    val faint get() = if (dark) Color(0x99FFFFFF) else Color(0x802A2420)
    val chip get() = if (dark) Color(0x29FFFFFF) else Color(0x142A2420)
    val chipOn get() = if (dark) Color(0xE6FFFFFF) else Color(0xFF2A2420)
    /** chipOn 위 글씨 */
    val onChipOn get() = if (dark) Color(0xFF111111) else Color(0xFFFFFBF4)
    val danger get() = if (dark) Color(0xFFFF9C9C) else Color(0xFFC0392B)
    val accent get() = if (dark) Color(0xFF8E7CFF) else Color(0xFF6A55E0)
    /** 시트·대화상자 바탕 */
    val sheet get() = if (dark) Color(0xFF1B1924) else Color(0xFFFBF6EE)
    /** 칸 바탕: B는 검정에 layout.json의 pa만큼, C는 종이 카드. */
    fun panel(pa: Float) = if (dark) Color.Black.copy(alpha = pa) else Color(0xFFFFFBF4).copy(alpha = (0.62f + pa).coerceAtMost(0.95f))
    /** layout.json 글씨색: C에서는 진한 글씨로 바꾼다. */
    fun onPanel(tc: Color) = if (dark) tc else text
}

/** DESIGN.md: 64 · 20 · 18 · 16 · 14 + 배지 12. */
object Size {
    val hero = 64.sp
    val title = 20.sp
    val body18 = 18.sp
    val body = 16.sp
    val sub = 14.sp
    val badge = 12.sp
}

data class FontOption(val key: String, val label: String)

object Fonts {
    val pretendard = FontFamily(
        Font(R.font.pretendard_regular, FontWeight.Normal),
        Font(R.font.pretendard_semibold, FontWeight.SemiBold),
        Font(R.font.pretendard_bold, FontWeight.Bold),
    )
    val gowunDodum = FontFamily(Font(R.font.gowun_dodum))
    val nanumMyeongjo = FontFamily(
        Font(R.font.nanum_myeongjo, FontWeight.Normal),
        Font(R.font.nanum_myeongjo_bold, FontWeight.Bold),
    )
    val nanumPen = FontFamily(Font(R.font.nanum_pen))

    val builtIn = listOf(
        FontOption(FontKeys.PRETENDARD, "프리텐다드"),
        FontOption(FontKeys.SYSTEM, "폰 글씨체"),
        FontOption(FontKeys.GOWUN_DODUM, "고운돋움"),
        FontOption(FontKeys.NANUM_MYEONGJO, "나눔명조"),
        FontOption(FontKeys.NANUM_PEN, "나눔손글씨 펜"),
    )

    private val customCache = mutableMapOf<String, FontFamily>()

    fun family(key: String, custom: List<CustomFont>): FontFamily = when {
        key == FontKeys.PRETENDARD -> pretendard
        key == FontKeys.GOWUN_DODUM -> gowunDodum
        key == FontKeys.NANUM_MYEONGJO -> nanumMyeongjo
        key == FontKeys.NANUM_PEN -> nanumPen
        key.startsWith("custom:") -> {
            val id = key.removePrefix("custom:")
            val cf = custom.find { it.id == id }
            if (cf == null || !File(cf.file).exists()) FontFamily.Default
            else customCache.getOrPut(cf.file) {
                try { FontFamily(Font(File(cf.file))) } catch (e: Exception) { FontFamily.Default }
            }
        }
        else -> FontFamily.Default // 폰 글씨체 따라가기
    }

    fun label(key: String, custom: List<CustomFont>): String =
        builtIn.find { it.key == key }?.label
            ?: custom.find { FontKeys.custom(it.id) == key }?.name
            ?: "폰 글씨체"
}

/** 앱 전체 글씨체. 설정 > 글씨체에서 바꾼다. */
val LocalAppFont = compositionLocalOf<FontFamily> { FontFamily.Default }

@Composable
fun AppTheme(appFont: FontFamily, content: @Composable () -> Unit) {
    // 줄이 바뀔 때 낱말 가운데가 끊기지 않게 한다.
    val base = TextStyle(fontFamily = appFont, color = Ink.text, lineBreak = LineBreak.Paragraph.copy(wordBreak = LineBreak.WordBreak.Phrase))
    val typo = Typography(
        bodyLarge = base.copy(fontSize = Size.body),
        bodyMedium = base.copy(fontSize = Size.sub),
        bodySmall = base.copy(fontSize = Size.badge),
        titleLarge = base.copy(fontSize = Size.title, fontWeight = FontWeight.Bold),
        titleMedium = base.copy(fontSize = Size.body18),
        labelLarge = base.copy(fontSize = Size.body, fontWeight = FontWeight.SemiBold),
        labelMedium = base.copy(fontSize = Size.sub),
        labelSmall = base.copy(fontSize = Size.badge, fontWeight = FontWeight.SemiBold),
    )
    MaterialTheme(
        colorScheme = if (Ink.dark) darkColorScheme(
            primary = Ink.accent,
            background = Ink.bg,
            surface = Color(0xFF221F2B),
            onSurface = Ink.text,
            onBackground = Ink.text,
        ) else lightColorScheme(
            primary = Ink.accent,
            background = Ink.bg,
            surface = Color(0xFFFBF6EE),
            onSurface = Ink.text,
            onBackground = Ink.text,
        ),
        typography = typo,
    ) {
        CompositionLocalProvider(LocalAppFont provides appFont, content = content)
    }
}
