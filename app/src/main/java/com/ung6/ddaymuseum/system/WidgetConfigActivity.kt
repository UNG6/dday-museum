package com.ung6.ddaymuseum.system

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.ung6.ddaymuseum.data.Repo
import com.ung6.ddaymuseum.logic.DDayCalc
import com.ung6.ddaymuseum.ui.AppTheme
import com.ung6.ddaymuseum.ui.Fonts
import com.ung6.ddaymuseum.ui.Hint
import com.ung6.ddaymuseum.ui.Ink
import com.ung6.ddaymuseum.ui.Panel
import com.ung6.ddaymuseum.ui.TopBar
import com.ung6.ddaymuseum.ui.screens.Radio

/** 위젯을 놓을 때(또는 길게 눌러 다시 설정할 때) 어떤 D-day를 띄울지 고른다. */
class WidgetConfigActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        setResult(RESULT_CANCELED, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID) { finish(); return }
        val repo = Repo.get(this)

        fun choose(ddayId: String) {
            repo.update { a -> a.copy(widgets = a.widgets + (id.toString() to ddayId)) }
            DDayWidget.draw(this, AppWidgetManager.getInstance(this), id, repo.data.value)
            setResult(RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id))
            finish()
        }

        setContent {
            val data by repo.data.collectAsState()
            Ink.dark = data.settings.uiStyle != "C"
            AppTheme(Fonts.family(data.settings.appFont, data.customFonts)) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .background(Ink.bg)
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(horizontal = 16.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    TopBar("위젯에 띄울 D-day", onBack = { finish() })
                    Panel(modifier = Modifier.fillMaxWidth()) {
                        val cur = data.widgets[id.toString()]
                        Radio(cur.isNullOrEmpty(), "홈 큰 칸과 같은 D-day", "홈에 띄운 D-day를 바꾸면 위젯도 따라 바뀌어요") { choose("") }
                        data.ddays.forEach { d ->
                            Radio(cur == d.id, d.name, DDayCalc.view(d).label) { choose(d.id) }
                        }
                    }
                    Hint("위젯을 길게 눌러 크기를 바꿀 수 있어요. 배경·글씨는 꾸미기 그대로 나와요(움직임 없이).")
                }
            }
        }
    }
}
