package com.ung6.ddaymuseum.data

import kotlinx.serialization.Serializable

/** 앱이 저장하는 전부. filesDir/app.json 하나에 JSON으로 들어간다. */
@Serializable
data class AppData(
    val ddays: List<DDay> = emptyList(),
    /** 홈에 크게 띄우는 대표 D-day. */
    val representativeId: String? = null,
    val settings: Settings = Settings(),
    val customFonts: List<CustomFont> = emptyList(),
    val version: Int = 1,
)

@Serializable
data class Settings(
    /** B = 어두운 유리(앱 기본), C = 스크랩 카드(설정에서 바꿈). */
    val uiStyle: String = "B",
    /** 앱 전체 글씨체. "system" = 폰 글씨체 따라가기(기본). */
    val appFont: String = FontKeys.SYSTEM,
    val sort: SortMode = SortMode.MANUAL,
)

@Serializable
enum class SortMode { MANUAL, NEAREST, NAME, CREATED }

@Serializable
data class DDay(
    val id: String,
    val name: String,
    /** 목표 날짜, yyyy-MM-dd. */
    val date: String,
    /** 시작일(선택). 있으면 {퍼센트}와 진행 막대를 쓴다. */
    val startDate: String? = null,
    val countMode: CountMode = CountMode.BASIC,
    val repeat: Repeat = Repeat.NONE,
    val phrase: Phrase = Phrase(),
    val hidden: Boolean = false,
    val decor: Decor = Decor(),
    val createdAt: Long = 0L,
)

/** 세는 방식. */
@Serializable
enum class CountMode {
    /** D-23 / D-DAY / D+100 */
    BASIC,
    /** 당일을 1일로 세기: '100일째' */
    DAY1,
    /** 주·개월 단위: '11개월 3일' */
    MONTHS,
}

@Serializable
enum class Repeat { NONE, YEARLY, MONTHLY, WEEKLY }

/**
 * 표시 문구. 비어 있으면 세는 방식의 기본 문구를 쓴다.
 * 자리표: {이름} {N} {날짜} {요일} {주} {개월} {퍼센트}
 */
@Serializable
data class Phrase(
    val before: String = "",
    val on: String = "",
    val after: String = "",
)

/** 꾸밈: 배경 + 글씨 + 모션. D-day마다 따로 갖는다. */
@Serializable
data class Decor(
    val bg: Background = Background(),
    val text: TextDecor = TextDecor(),
    val motion: Motion = Motion(),
)

@Serializable
enum class BgType { NONE, COLOR, GRADIENT, IMAGE, GIF, VIDEO }

@Serializable
enum class BgFit {
    /** 꽉 채우기(넘치는 부분은 잘림, 끌어서 고름) */
    CROP,
    /** 전체 보이기 + 빈 곳은 단색 */
    FIT,
    /** 전체 보이기 + 빈 곳은 같은 배경의 흐린 확대본 */
    FIT_BLUR,
}

@Serializable
data class Background(
    val type: BgType = BgType.NONE,
    val color1: String = "#16141C",
    val color2: String = "#3A2F5B",
    /** 앱 안에 복사해 둔 파일 경로(filesDir/media/...). */
    val file: String? = null,
    val fit: BgFit = BgFit.CROP,
    /** 끌어서 위치 옮기기·확대(영역 자르기). 1 = 원래 크기. */
    val scale: Float = 1f,
    /** 화면 너비·높이에 대한 비율. */
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    /** 0~1 */
    val blur: Float = 0f,
    /** 어둡게 덮기 0~1 */
    val dim: Float = 0f,
    /** 영상 구간 자르기(밀리초). end 0 = 끝까지. */
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 0L,
    val durationMs: Long = 0L,
    /** 영상 소리. 기본은 끔. */
    val sound: Boolean = false,
    val volume: Float = 0.6f,
)

@Serializable
data class TextDecor(
    /** "" = 앱 글씨체를 따른다. */
    val font: String = "",
    val sizeSp: Float = 64f,
    val color: String = "#FFFFFF",
    val bold: Boolean = true,
    val shadow: Boolean = true,
    val letterSpacing: Float = 0f,
    /** 꾸미기 화면에서 끌어 옮긴 위치(화면 비율, 0 = 기본 자리). */
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val rotation: Float = 0f,
)

@Serializable
enum class Appear { NONE, FADE, GLITCH, SHAKE, RISE, ZOOM, TYPE, BLUR }

@Serializable
enum class Idle { STILL, BREATHE, GLITCH }

@Serializable
data class Motion(
    val appear: Appear = Appear.FADE,
    /** 나오는 시점(초). 기본 0초. */
    val delaySec: Float = 0f,
    val idle: Idle = Idle.STILL,
    /** 1 = 기본 속도. 2 = 두 배 빠르게. */
    val speed: Float = 1f,
)

@Serializable
data class CustomFont(
    val id: String,
    val name: String,
    val file: String,
)

object FontKeys {
    const val SYSTEM = "system"
    const val PRETENDARD = "pretendard"
    const val GOWUN_DODUM = "gowun_dodum"
    const val NANUM_MYEONGJO = "nanum_myeongjo"
    const val NANUM_PEN = "nanum_pen"
    fun custom(id: String) = "custom:$id"
}
