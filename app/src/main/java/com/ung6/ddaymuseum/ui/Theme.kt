package com.ung6.ddaymuseum.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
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

/** B 어두운 유리 (앱 기본). */
object Ink {
    val bg = Color(0xFF16141C)
    val text = Color(0xFFFFFFFF)
    val tab = Color(0xFFF5F5F5)
    val sub = Color(0xCCFFFFFF)
    val faint = Color(0x99FFFFFF)
    val chip = Color(0x29FFFFFF)
    val chipOn = Color(0xE6FFFFFF)
    val danger = Color(0xFFFF9C9C)
    val accent = Color(0xFF8E7CFF)
    /** 칸 바탕: 검정에 layout.json의 pa만큼. */
    fun panel(pa: Float) = Color.Black.copy(alpha = pa)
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
    val base = TextStyle(fontFamily = appFont, color = Ink.text)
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
        colorScheme = darkColorScheme(
            primary = Ink.accent,
            background = Ink.bg,
            surface = Color(0xFF221F2B),
            onSurface = Ink.text,
            onBackground = Ink.text,
        ),
        typography = typo,
    ) {
        CompositionLocalProvider(LocalAppFont provides appFont, content = content)
    }
}
