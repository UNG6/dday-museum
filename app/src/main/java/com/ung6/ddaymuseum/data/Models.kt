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
    /** 달력 일정. */
    val events: List<CalEvent> = emptyList(),
    /** 달력 그림(달마다·1년 한 장). */
    val calendar: CalendarDecor = CalendarDecor(),
    /** 클립 박물관 전시물(순서 = 내 순서). */
    val museum: List<MuseumItem> = emptyList(),
    /** 박물관 분류. */
    val categories: List<String> = listOf("기본"),
    /** 새 소식을 가져오는 채널·바로가기. */
    val channels: List<Channel> = emptyList(),
    /** 가져온 새 영상(최근 것만 보관). */
    val news: List<NewsItem> = emptyList(),
    /** 위젯 번호 → 보여 줄 D-day id ("" = 대표 따라가기). */
    val widgets: Map<String, String> = emptyMap(),
    val version: Int = 2,
)

@Serializable
data class Settings(
    /** B = 어두운 유리(앱 기본), C = 스크랩 카드(설정에서 바꿈). */
    val uiStyle: String = "B",
    /** 앱 전체 글씨체. "system" = 폰 글씨체 따라가기(기본). */
    val appFont: String = FontKeys.SYSTEM,
    val sort: SortMode = SortMode.MANUAL,
    /** 알림 전체 켜기. */
    val notify: Boolean = true,
    /** 라이브 배경화면에 띄울 D-day ("" = 대표). */
    val wallpaperDDay: String = "",
    /** 박물관 정렬: "manual" | "new" | "old" | "name" */
    val museumSort: String = "manual",
    /** 새 소식 확인 간격(시간). */
    val newsEveryHours: Int = 6,
    /** 일주일에 한 번 폰 다운로드 폴더에 백업. */
    val autoBackup: Boolean = true,
    /** 홈에 보일 칸. */
    val homeList: Boolean = true,
    val homeCalendar: Boolean = true,
    /** 라이브 배경화면의 글자 높이(화면 비율). 0 = 기본 자리. */
    val wallpaperTextY: Float = 0f,
    /** 위젯 글자 자리: auto | top | mid | bottom. auto는 사진 배경이면 아래. */
    val widgetText: String = "auto",
    /** 처음 사용법을 봤는지. */
    val guideSeen: Boolean = false,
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
    val alert: Alert = Alert(),
    /** 달력 일정에서 만든 D-day면 그 일정 id. */
    val eventId: String? = null,
)

/** D-day·일정 알림. */
@Serializable
data class Alert(
    val on: Boolean = false,
    /** 며칠 전에 알릴지(0 = 당일). */
    val daysBefore: List<Int> = listOf(0),
    /** "HH:mm" */
    val time: String = "09:00",
    /** 알람처럼 크게(소리·진동 강하게). */
    val loud: Boolean = false,
)

@Serializable
data class CalEvent(
    val id: String,
    val name: String,
    /** yyyy-MM-dd */
    val date: String,
    /** "HH:mm", null = 하루 종일 */
    val time: String? = null,
    val color: String = "#FFFFFF",
    val repeat: Repeat = Repeat.NONE,
    val memo: String = "",
    /** 날짜 칸에 붙이는 작은 그림 글자(이모지 하나). */
    val sticker: String = "",
    /** 알림: 몇 분 전 (null = 없음). */
    val remindMin: Int? = null,
    /** 'D-day로 보기'를 켜면 연결된 D-day id. */
    val ddayId: String? = null,
)

@Serializable
enum class CalImageMode {
    /** 그림 그대로 + 일정 표시만 */
    AS_IS,
    /** 그림의 숫자 위에 앱 숫자를 덮기 */
    COVER,
    /** 그림은 배경으로만, 앱 달력을 위에 */
    BG_ONLY,
}

/** 받은 달력 그림과 맞추는 방법. 격자 칸은 그림에 대한 비율(0~1). */
@Serializable
data class CalImage(
    val file: String,
    val mode: CalImageMode = CalImageMode.AS_IS,
    val left: Float = 0.05f,
    val top: Float = 0.3f,
    val right: Float = 0.95f,
    val bottom: Float = 0.95f,
    /** 그림 달력이 월요일부터 시작하면 true. */
    val mondayFirst: Boolean = false,
    /** 줄 수(0 = 그 달에 맞춰 자동). */
    val rows: Int = 0,
)

@Serializable
data class CalendarDecor(
    /** "yyyy-MM" → 그 달 그림 */
    val months: Map<String, CalImage> = emptyMap(),
    /** "yyyy" → 1년 한 장 그림 */
    val years: Map<String, CalImage> = emptyMap(),
    /** 모든 달 공통 배경(달 그림이 없을 때). */
    val bg: Background = Background(),
    val zoomOnTap: Boolean = true,
)

@Serializable
enum class MuseumKind { YOUTUBE, PHOTO, VIDEO, GIF, X, INSTAGRAM, LINK }

@Serializable
data class MuseumItem(
    val id: String,
    val kind: MuseumKind,
    val title: String,
    val category: String = "기본",
    /** 원본 링크(유튜브·X·인스타). */
    val url: String = "",
    /** 유튜브 영상 id. */
    val videoId: String = "",
    val shorts: Boolean = false,
    /** 구간(초). end 0 = 끝까지. */
    val startSec: Float = 0f,
    val endSec: Float = 0f,
    /** 앱 안에 복사해 둔 파일(사진·영상·GIF) 또는 썸네일. */
    val file: String? = null,
    val thumb: String? = null,
    val note: String = "",
    val createdAt: Long = 0L,
)

@Serializable
enum class ChannelKind { YOUTUBE, X, INSTAGRAM }

@Serializable
data class Channel(
    val id: String,
    val kind: ChannelKind,
    val name: String,
    val url: String,
    /** 유튜브 채널 id (UC...). */
    val channelId: String = "",
    val notify: Boolean = true,
    val shorts: Boolean = true,
    val category: String = "기본",
)

@Serializable
data class NewsItem(
    val videoId: String,
    val channelId: String,
    val channelName: String,
    val title: String,
    /** 올린 시각(epoch ms). */
    val published: Long,
    val shorts: Boolean = false,
    val seen: Boolean = false,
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
