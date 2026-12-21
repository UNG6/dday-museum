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
    )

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
}
