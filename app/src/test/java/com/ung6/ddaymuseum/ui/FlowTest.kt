package com.ung6.ddaymuseum.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.hasClickAction
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import com.ung6.ddaymuseum.MainActivity
import com.ung6.ddaymuseum.data.AppData
import com.ung6.ddaymuseum.data.Background
import com.ung6.ddaymuseum.data.BgType
import com.ung6.ddaymuseum.data.DDay
import com.ung6.ddaymuseum.data.Decor
import com.ung6.ddaymuseum.data.Appear
import com.ung6.ddaymuseum.data.Motion
import com.ung6.ddaymuseum.data.Repo
import com.ung6.ddaymuseum.data.Settings
import com.ung6.ddaymuseum.data.TextDecor
import com.ung6.ddaymuseum.system.AutoBackup
import com.ung6.ddaymuseum.system.Render
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate

/** 진짜 앱을 켜서 처음 쓰는 사람처럼 눌러 본다. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w384dp-h833dp-xxhdpi")
class FlowTest {
    @get:Rule val rule = createEmptyComposeRule()
    private val ctx get() = ApplicationProvider.getApplicationContext<Context>()
    private var scenario: ActivityScenario<MainActivity>? = null

    private fun start(data: AppData) {
        runCatching { androidx.work.WorkManager.initialize(ctx, androidx.work.Configuration.Builder().build()) }
        Repo.get(ctx).update { data }
        HomeMetrics.heroTop = null
        scenario = ActivityScenario.launch(MainActivity::class.java)
        rule.waitForIdle()
    }

    @After fun close() { scenario?.close() }

    private fun shot(name: String, wait: Boolean = false) {
        if (wait) repeat(15) { Thread.sleep(100); rule.waitForIdle() }
        rule.waitForIdle()
        scenario!!.onActivity { a ->
            val root = a.window.decorView
            val bmp = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
            root.draw(Canvas(bmp))
            val dir = File("build/screens").apply { mkdirs() }
            File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    /** 자리를 알아볼 수 있는 사진: 왼쪽 빨강 → 오른쪽 파랑, 가운데 흰 원, 바둑판 줄. */
    private fun photo(name: String, w: Int, h: Int, bright: Boolean = false): String {
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(b); val p = Paint()
        for (i in 0 until 8) {
            p.color = if (bright) Color.rgb(235 + i * 2, 240, 250 - i * 3) else Color.rgb(200 - i * 24, 60, 40 + i * 28)
            c.drawRect(w * i / 8f, 0f, w * (i + 1) / 8f, h.toFloat(), p)
            p.color = Color.argb(200, 20, 20, 30); p.textSize = h / 8f
            c.drawText("$i", w * (i + 0.3f) / 8f, h / 2f, p)
        }
        val f = File(Repo.get(ctx).mediaDir(), name)
        f.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        return f.absolutePath
    }

    private fun sample(bg: Background, text: TextDecor = TextDecor()) = AppData(
        ddays = listOf(
            DDay("a", "여름 휴가", LocalDate.now().plusDays(23).toString(), decor = Decor(bg, text, Motion(appear = Appear.NONE))),
            DDay("b", "친구 생일", LocalDate.now().plusDays(3).toString()),
            DDay("c", "새해", LocalDate.now().plusDays(9).toString()),
        ),
        representativeId = "a", settings = Settings(guideSeen = true, appFont = "pretendard"),
    )

    /** F1·F2: 처음 켜기 → 사용법 → 이름·날짜 → 완성 */
    @Test fun firstRun() {
        start(AppData(settings = Settings(appFont = "pretendard")))
        shot("30_guide1")
        repeat(4) { i -> rule.onNodeWithText("다음").performClick(); rule.waitForIdle(); shot("3${i + 1}_guide${i + 2}") }
        rule.onNodeWithText("첫 D-day 만들기").performClick()
        rule.waitForIdle()
        shot("35_new")
        // 날짜 없이 저장을 누르면 무엇이 빠졌는지 알려 준다
        rule.onNodeWithText("저장").performClick()
        rule.onNodeWithText("이름을 적어 주세요.").assertIsDisplayed()
        rule.onNode(hasSetTextAction()).performTextInput("여름 휴가")
        rule.onNodeWithText("저장").performClick()
        rule.waitForIdle()
        // 날짜를 안 누르면 확인이 안 된다
        rule.onNodeWithText("확인").assertIsNotEnabled()
        rule.onAllNodes(hasText(" 15, ", substring = true) and hasClickAction())[0].performClick()
        rule.onNodeWithText("확인").performClick()
        rule.waitForIdle()
        shot("36_new_filled")
        rule.onNodeWithText("저장").performClick()
        rule.waitForIdle()
        shot("37_detail_new")
        assertEquals("여름 휴가", Repo.get(ctx).data.value.ddays.single().name)
        assertEquals(LocalDate.now().withDayOfMonth(15).toString(), Repo.get(ctx).data.value.ddays.single().date)
        assertTrue(Repo.get(ctx).data.value.settings.guideSeen)
        rule.onNodeWithContentDescription("뒤로").performClick()
        rule.waitForIdle()
        shot("38_home_new")
        // F3: 홈에서 한 번에 꾸미기로
        rule.onNodeWithText("내 사진을 배경으로").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("사진·GIF").assertIsDisplayed()
    }

    /** 지우면 목록으로 한 번만 돌아간다 */
    @Test fun deleteGoesBackOnce() {
        start(sample(Background()))
        rule.onNodeWithText("D-23").performClick()
        rule.onNodeWithText("지우기").performScrollTo().performClick()
        rule.onAllNodesWithText("지우기").let { it[it.fetchSemanticsNodes().lastIndex] }.performClick()
        rule.waitForIdle()
        assertEquals(2, Repo.get(ctx).data.value.ddays.size)
        rule.onNodeWithText("꾸미기").assertIsDisplayed()
    }

    @Test fun removeLastClipGoesBackOnce() {
        start(sample(Background()).copy(museum = listOf(com.ung6.ddaymuseum.data.MuseumItem("x", com.ung6.ddaymuseum.data.MuseumKind.X, "하나뿐", url = "https://x.com/a/status/1"))))
        rule.onNodeWithText("박물관").performClick()
        rule.onNodeWithText("하나뿐").performClick()
        rule.onNodeWithText("빼기").performScrollTo().performClick()
        rule.onAllNodesWithText("빼기").let { it[it.fetchSemanticsNodes().lastIndex] }.performClick()
        rule.waitForIdle()
        rule.onNodeWithText("아직 전시물이 없어요").assertIsDisplayed()
    }

    /** 사용법을 뒤로가기로 닫아도 다시 안 나온다 */
    @Test fun guideClosesWithBack() {
        start(AppData())
        scenario!!.onActivity { it.onBackPressedDispatcher.onBackPressed() }
        rule.waitForIdle()
        assertTrue(Repo.get(ctx).data.value.settings.guideSeen)
        rule.onNodeWithText("전에 쓰던 백업 불러오기").assertIsDisplayed()
        shot("39_home_empty")
    }

    /** 옮긴 흰 글씨는 밝은 종이에서도 사진 위에서는 흰색 */
    @Test fun paperMoved() {
        val d = sample(Background(type = BgType.IMAGE, file = photo("pm.png", 900, 1900)), TextDecor(offsetY = 0.2f))
        start(d.copy(settings = d.settings.copy(uiStyle = "C"))); shot("69_paper_moved", true)
    }

    @Test fun blockedAlert() {
        org.robolectric.Shadows.shadowOf(ctx.getSystemService(android.app.NotificationManager::class.java)).setNotificationsEnabled(false)
        val d = sample(Background())
        start(d.copy(ddays = d.ddays.map { it.copy(alert = com.ung6.ddaymuseum.data.Alert(on = true, daysBefore = listOf(0, 1))) }))
        rule.onNodeWithText("D-23").performClick()
        rule.waitForIdle()
        shot("56_alert_blocked")
        rule.onNodeWithText("알림 켜기").assertExists()
    }

    /** C3: 쓰다가 뒤로 가면 묻는다 */
    @Test fun asksBeforeLosingInput() {
        start(AppData(settings = Settings(guideSeen = true)))
        rule.onNodeWithText("첫 D-day 만들기").performClick()
        rule.onNode(hasSetTextAction()).performTextInput("시험")
        rule.onNodeWithContentDescription("뒤로").performClick()
        rule.onNodeWithText("저장하지 않고 나갈까요?").assertExists()
        rule.onNodeWithText("계속 쓰기").performClick()
        rule.onNodeWithText("시험").assertExists()
    }

    @Test fun photoLeft() { start(sample(Background(type = BgType.IMAGE, file = photo("l.png", 1600, 800), offsetX = 5f))); shot("40_photo_left", true) }
    @Test fun photoRight() { start(sample(Background(type = BgType.IMAGE, file = photo("r.png", 1600, 800), offsetX = -5f))); shot("41_photo_right", true) }
    @Test fun photoBright() { start(sample(Background(type = BgType.IMAGE, file = photo("b.png", 900, 1900, true)))); shot("42_photo_bright", true) }

    /** A3: 옮긴 글씨가 꾸미기와 홈에서 같은 자리 */
    @Test fun movedText() {
        start(sample(Background(type = BgType.IMAGE, file = photo("m.png", 900, 1900)), TextDecor(offsetX = 0.12f, offsetY = 0.26f, rotation = -8f)))
        shot("43_moved_home", true)
        rule.onNodeWithText("꾸미기").performClick()
        rule.waitForIdle()
        rule.onNodeWithText("글씨").performClick()
        shot("44_moved_deco", true)
    }

    @Test fun longPhrase() {
        val d = sample(Background(type = BgType.GRADIENT), TextDecor(sizeSp = 120f))
        start(d.copy(ddays = d.ddays.map { if (it.id == "a") it.copy(phrase = com.ung6.ddaymuseum.data.Phrase(before = "휴가까지 {N}일")) else it }))
        shot("45_long_phrase")
    }

    @Test fun detailWithPhoto() {
        start(sample(Background(type = BgType.IMAGE, file = photo("d.png", 900, 1900, true))))
        rule.onNodeWithText("D-23").performClick()
        shot("46_detail_photo", true)
    }

    /** E1: 클립 찾기 → 열기 → 구간 고치기 → 저장 */
    @Test fun findAndFixClip() {
        val clips = (1..40).map { com.ung6.ddaymuseum.data.MuseumItem("m$it", com.ung6.ddaymuseum.data.MuseumKind.YOUTUBE, if (it == 37) "마지막 보스전" else "클립 $it", videoId = "aaaaaaaaaaa", url = "https://youtu.be/aaaaaaaaaaa", startSec = 10f, endSec = 20f, createdAt = 1_790_000_000_000L + it) }
        start(sample(Background()).copy(museum = clips))
        rule.onNodeWithText("박물관").performClick()
        rule.onNodeWithContentDescription("찾기").performClick()
        rule.onNode(hasSetTextAction()).performTextInput("보스")
        rule.waitForIdle()
        shot("50_search")
        rule.onNodeWithText("마지막 보스전").performClick()
        rule.waitForIdle()
        shot("51_clip")
        rule.onNodeWithText("구간 고치기").performScrollTo().performClick()
        rule.waitForIdle()
        shot("52_clip_edit")
        rule.onNodeWithText("0:20").performScrollTo().performTextReplacement("0:35")
        rule.onNodeWithText("저장").performClick()
        rule.waitForIdle()
        assertEquals(35f, Repo.get(ctx).data.value.museum.find { it.id == "m37" }!!.endSec)
        assertEquals(40, Repo.get(ctx).data.value.museum.size)
    }

    /** C2: 쓰는 파일은 묻고 나서 지운다 */
    @Test fun asksBeforeDeletingFile() {
        val f = photo("use.png", 300, 300)
        start(sample(Background(type = BgType.IMAGE, file = f)))
        rule.onNodeWithContentDescription("설정").performClick()
        rule.onNodeWithText("올린 사진·영상과 용량").performScrollTo().performClick()
        rule.waitForIdle()
        rule.onAllNodesWithContentDescription("use.png")[0].performClick()
        rule.onNodeWithText("지우기").performClick()
        rule.waitForIdle()
        assertTrue(File(f).exists())
        rule.onNodeWithText("1개를 지울까요?").assertExists()
        rule.onNodeWithText("지우기").performClick()
        rule.waitForIdle()
        assertFalse(File(f).exists())
        assertEquals(BgType.NONE, Repo.get(ctx).data.value.ddays[0].decor.bg.type)
    }

    @Test fun smallWidget() {
        val d = sample(Background(type = BgType.IMAGE, file = photo("sw.png", 1600, 800)))
        listOf(60 to 40, 180 to 80, 180 to 180).forEach { (w, h) ->
            val b = Render.widgetBitmap(ctx, d, d.ddays[0], w * 3, h * 3, 3f)
            File("build/screens").mkdirs()
            File("build/screens/48_widget_${w}x$h.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    /** 배경을 고르기 전과 후에 홈 글씨 자리가 같다 */
    @Test fun heroStaysPut() {
        start(sample(Background()))
        val before = HomeMetrics.heroTop
        shot("57_home_no_bg")
        Repo.get(ctx).update { a -> a.copy(ddays = a.ddays.map { it.copy(decor = it.decor.copy(bg = Background(type = BgType.GRADIENT))) }) }
        rule.waitForIdle()
        assertEquals(before!!, HomeMetrics.heroTop!!, 0.5f)
    }

    /** F7: 홈 칸을 끄면 배경이 넓게 보인다 */
    @Test fun quietHome() {
        val d = sample(Background(type = BgType.IMAGE, file = photo("q.png", 900, 1900)))
        start(d.copy(settings = d.settings.copy(homeList = false, homeCalendar = false)))
        shot("53_quiet_home", true)
    }

    @Test fun calendarPicture() {
        val f = photo("cal.png", 900, 1200)
        val ym = java.time.YearMonth.now().toString()
        start(sample(Background()).copy(calendar = com.ung6.ddaymuseum.data.CalendarDecor(months = mapOf(ym to com.ung6.ddaymuseum.data.CalImage(f)))))
        rule.onNodeWithText("달력").performClick()
        shot("54_cal_picture", true)
        rule.onNodeWithText("이 달 그림 (받은 달력 이미지)").performScrollTo().performClick()
        shot("55_cal_adjust", true)
    }

    private fun full(style: String): AppData {
        val d = sample(Background(type = BgType.IMAGE, file = photo("z.png", 900, 1900, true)))
        return d.copy(settings = d.settings.copy(uiStyle = style))
    }
    @Test @Config(qualifiers = "w360dp-h640dp-xxhdpi") fun shortPhone() { start(full("B")); shot("60_short_home", true); rule.onNodeWithText("꾸미기").performClick(); shot("61_short_deco", true) }
    @Test @Config(qualifiers = "w833dp-h384dp-land-xxhdpi") fun landscape() { start(full("B")); shot("62_land_home", true); rule.onNodeWithText("달력").performScrollTo().performClick(); shot("63_land_cal", true) }
    @Test fun paperTheme() {
        start(full("C")); shot("64_paper_home", true)
        rule.onNodeWithText("D-23").performClick(); shot("65_paper_detail", true)
        rule.onNodeWithText("편집").performClick(); shot("66_paper_edit", true)
    }
    @Test fun paperGuide() { start(AppData(settings = Settings(uiStyle = "C", appFont = "pretendard"))); rule.onNodeWithText("다음").performClick(); shot("67_paper_guide") }
    @Test fun paperDecorate() { start(full("C")); rule.onNodeWithText("꾸미기").performClick(); shot("68_paper_deco", true) }

    /** C4: 저장 파일이 깨지면 바로 전 상태로 */
    @Test fun brokenFileFallsBack() {
        val make = Repo::class.java.getDeclaredConstructor(Context::class.java).apply { isAccessible = true }
        val r1 = make.newInstance(ctx) as Repo
        r1.update { AppData(ddays = listOf(DDay("x", "하나", "2027-01-01"))) }
        r1.update { it.copy(ddays = it.ddays + DDay("y", "둘", "2027-01-02")) }
        File(ctx.filesDir, "app.json").writeText("{깨짐")
        val r2 = make.newInstance(ctx) as Repo
        assertEquals(listOf("하나"), r2.data.value.ddays.map { it.name })
    }

    /** C1 */
    @Test fun backupRules() {
        assertFalse(AutoBackup.worthSaving(AppData()))
        assertTrue(AutoBackup.worthSaving(sample(Background())))
        val now = 1_800_000_000_000L
        assertTrue(AutoBackup.due(0, now)); assertFalse(AutoBackup.due(now - 86_400_000L, now)); assertTrue(AutoBackup.due(now - 8 * 86_400_000L, now))
    }

    /** A2: 위젯 그림 */
    @Test fun widgetPicture() {
        val d = sample(Background(type = BgType.IMAGE, file = photo("w.png", 1600, 800), offsetX = 5f))
        val b = Render.widgetBitmap(ctx, d, d.ddays[0], 900, 450, 3f)
        File("build/screens").mkdirs()
        File("build/screens/47_widget.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        assertTrue("위젯 왼쪽에 빈 곳", Color.red(b.getPixel(8, 225)) > 60)
    }
}
