package com.ung6.ddaymuseum.ui

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import com.ung6.ddaymuseum.data.AppData
import com.ung6.ddaymuseum.data.Appear
import com.ung6.ddaymuseum.data.Background
import com.ung6.ddaymuseum.data.BgType
import com.ung6.ddaymuseum.data.CountMode
import com.ung6.ddaymuseum.data.DDay
import com.ung6.ddaymuseum.data.Decor
import com.ung6.ddaymuseum.data.Motion
import com.ung6.ddaymuseum.data.Repeat
import com.ung6.ddaymuseum.data.Settings
import com.ung6.ddaymuseum.data.FontKeys
import com.ung6.ddaymuseum.ui.screens.DDayDetailScreen
import com.ung6.ddaymuseum.ui.screens.DDayEditScreen
import com.ung6.ddaymuseum.ui.screens.DDayListScreen
import com.ung6.ddaymuseum.ui.screens.DecorateScreen
import com.ung6.ddaymuseum.ui.screens.HomeScreen
import com.ung6.ddaymuseum.ui.screens.SettingsScreen
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate

/**
 * 화면을 그림으로 저장한다(app/build/screens 폴더).
 * 실행: ./gradlew testDebugUnitTest --tests ScreenshotTest
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w384dp-h833dp-xxhdpi")
class ScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<androidx.activity.ComponentActivity>()

    private val today = LocalDate.now()
    private val noMotion = Motion(appear = Appear.NONE)
    private val sample = AppData(
        ddays = listOf(
            DDay("a", "2028 수능", today.plusDays(335).toString(), decor = Decor(bg = Background(type = BgType.GRADIENT), motion = noMotion), startDate = today.minusDays(20).toString()),
            DDay("b", "크리스마스", today.plusDays(6).toString(), repeat = Repeat.YEARLY),
            DDay("c", "2027 새해", today.plusDays(13).toString()),
            DDay("d", "실버 팰리스", today.minusDays(5).toString(), countMode = CountMode.DAY1),
            DDay("e", "생일 파티 준비하고 선물 사기", today.plusDays(30).toString(), hidden = true),
        ),
        representativeId = "a",
        settings = Settings(appFont = FontKeys.PRETENDARD),
        events = listOf(
            com.ung6.ddaymuseum.data.CalEvent("e1", "휴가 출발", today.plusDays(2).toString(), color = "#FF8FB1", ddayId = "ed", memo = "짐 챙기기"),
            com.ung6.ddaymuseum.data.CalEvent("e2", "친구 생일", today.plusDays(9).toString(), time = "19:00", color = "#8FD3FF", sticker = "🎂"),
        ),
        museum = listOf(
            com.ung6.ddaymuseum.data.MuseumItem("m1", com.ung6.ddaymuseum.data.MuseumKind.YOUTUBE, "보스전 연출 — 3막 마지막 장면", category = "게임", videoId = "aaaaaaaaaaa", startSec = 511f, endSec = 532f, createdAt = 1L),
            com.ung6.ddaymuseum.data.MuseumItem("m2", com.ung6.ddaymuseum.data.MuseumKind.YOUTUBE, "숏폼 하이라이트", category = "게임", videoId = "bbbbbbbbbbb", shorts = true, startSec = 12f, endSec = 41f, createdAt = 2L),
            com.ung6.ddaymuseum.data.MuseumItem("m3", com.ung6.ddaymuseum.data.MuseumKind.GIF, "춤추는 짤", createdAt = 3L),
            com.ung6.ddaymuseum.data.MuseumItem("m4", com.ung6.ddaymuseum.data.MuseumKind.X, "신규 캐릭터 공개 게시물", url = "https://x.com/a/status/1", createdAt = 4L),
        ),
        categories = listOf("기본", "게임"),
        channels = listOf(
            com.ung6.ddaymuseum.data.Channel("c1", com.ung6.ddaymuseum.data.ChannelKind.YOUTUBE, "게임 공식", "https://youtube.com/channel/UCx", "UCx"),
            com.ung6.ddaymuseum.data.Channel("c2", com.ung6.ddaymuseum.data.ChannelKind.X, "@game_official", "https://x.com/game_official"),
        ),
        news = listOf(
            com.ung6.ddaymuseum.data.NewsItem("v1", "UCx", "게임 공식", "캐릭터 PV 공개", System.currentTimeMillis() - 3_600_000),
            com.ung6.ddaymuseum.data.NewsItem("v2", "UCx", "게임 공식", "신규 이벤트 소개", System.currentTimeMillis() - 86_400_000, shorts = true, seen = true),
        ),
    ).let { it.copy(ddays = it.ddays + DDay("ed", "휴가 출발", today.plusDays(2).toString(), eventId = "e1", hidden = true)) }

    private fun shot(name: String, content: @Composable () -> Unit) {
        val layout = LayoutSpec.load(ApplicationProvider.getApplicationContext())
        rule.setContent {
            AppTheme(Fonts.pretendard) { Box(Modifier.fillMaxSize().background(Ink.bg)) { content() } }
        }
        rule.waitForIdle()
        val root = rule.activity.window.decorView
        val bmp = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
        rule.runOnUiThread { root.draw(android.graphics.Canvas(bmp)) }
        val dir = File("build/screens").apply { mkdirs() }
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private val layout get() = LayoutSpec.load(ApplicationProvider.getApplicationContext())

    @Test fun home() = shot("01_home") { HomeScreen(sample, layout, 0, {}, {}, {}) }
    @Test fun layoutLoads() {
        val l = layout
        org.junit.Assert.assertEquals(69f, l.home("cal").y, 0.01f)
        org.junit.Assert.assertEquals(31f, l.home("tabs").y, 0.01f)
        org.junit.Assert.assertEquals(58f, l.screen("deco", "sheet").y, 0.01f)
    }
    @Test fun homeEmpty() = shot("02_home_empty") { HomeScreen(AppData(), layout, 0, {}, {}, {}) }
    @Test fun list() = shot("03_list") { DDayListScreen(sample, layout, {}, {}, {}, {}, { _, _ -> }) }
    @Test fun detail() = shot("04_detail") { DDayDetailScreen(sample.ddays[0], sample, layout, {}, {}, {}, {}, {}, {}) }
    @Test fun edit() = shot("05_edit") { DDayEditScreen(sample.ddays[0], false, {}, {}) }
    @Test fun decorate() = shot("06_decorate") {
        DecorateScreen(sample.ddays[0], sample, layout, { error("x") }, { "" }, {}, {})
    }
    @Test fun settings() = shot("07_settings") { SettingsScreen(sample, layout, {}, {}, { "" }, {}) }

    @Test @Config(qualifiers = "w360dp-h640dp-xxhdpi") fun homeShortPhone() = shot("08_home_short") { HomeScreen(sample, layout, 0, {}, {}, {}) }
    @Test @Config(qualifiers = "w360dp-h640dp-xxhdpi") fun homeEmptyShort() = shot("09_home_empty_short") { HomeScreen(AppData(), layout, 0, {}, {}, {}) }
    @Test fun calendar() = shot("10_calendar") {
        com.ung6.ddaymuseum.ui.screens.CalendarScreen(sample, layout, null, {}, {}, {}, {}, {}, {})
    }
    @Test fun year() = shot("11_year") {
        com.ung6.ddaymuseum.ui.screens.YearScreen(sample, today.year, {}, {}, {}, {}, {})
    }
    @Test fun event() = shot("12_event") {
        com.ung6.ddaymuseum.ui.screens.EventEditScreen(sample.events[0], false, sample, {}, { _, _, _, _ -> }, {})
    }
    @Test fun museum() = shot("13_museum") {
        com.ung6.ddaymuseum.ui.screens.MuseumScreen(sample, layout, {}, {}, {}, { _, _, _, _ -> }, { _, _ -> }, {})
    }
    @Test fun museumView() = shot("14_museum_view_x") {
        com.ung6.ddaymuseum.ui.screens.MuseumViewScreen(sample, sample.museum, "m4", {}, {}, {})
    }
    @Test fun museumAdd() = shot("15_museum_add") {
        com.ung6.ddaymuseum.ui.screens.MuseumAddScreen(sample, "", 1, { error("x") }, { null }, emptyList(), {}, {}, {})
    }
    @Test fun news() = shot("16_news") {
        com.ung6.ddaymuseum.ui.screens.NewsScreen(sample, {}, {}, {}, {}, {}, {})
    }
    @Test fun channel() = shot("17_channel") {
        com.ung6.ddaymuseum.ui.screens.ChannelAddScreen(sample, sample.channels[0], {}, {}, {}, {})
    }
    @Test fun gallery() = shot("18_gallery") {
        com.ung6.ddaymuseum.ui.screens.GalleryScreen(sample, emptyList(), { emptyList() }, {}, {})
    }
    @Test fun styleC() {
        Ink.dark = false
        try { shot("19_home_style_c") { HomeScreen(sample.copy(ddays = sample.ddays.map { it.copy(decor = Decor(motion = noMotion)) }), layout, 0, {}, {}, {}) } } finally { Ink.dark = true }
    }
    @Test fun editPhrase() = shot("20_edit") { DDayEditScreen(sample.ddays[3].copy(alert = com.ung6.ddaymuseum.data.Alert(on = true, daysBefore = listOf(0, 1))), false, {}, {}) }
}
