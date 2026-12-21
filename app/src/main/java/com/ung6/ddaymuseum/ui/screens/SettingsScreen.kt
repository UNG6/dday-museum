package com.ung6.ddaymuseum.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.ung6.ddaymuseum.data.AppData
import com.ung6.ddaymuseum.data.FontKeys
import com.ung6.ddaymuseum.data.Settings
import com.ung6.ddaymuseum.ui.Fonts
import com.ung6.ddaymuseum.ui.Ink
import com.ung6.ddaymuseum.ui.LayoutSpec
import com.ung6.ddaymuseum.ui.Panel
import com.ung6.ddaymuseum.ui.Pill
import com.ung6.ddaymuseum.ui.SectionLabel
import com.ung6.ddaymuseum.ui.SettingRow
import com.ung6.ddaymuseum.ui.Size
import com.ung6.ddaymuseum.ui.TopBar
import com.ung6.ddaymuseum.ui.VGap
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    data: AppData,
    layout: LayoutSpec,
    onHome: () -> Unit,
    onSettings: ((Settings) -> Settings) -> Unit,
    addFont: suspend (Uri) -> String,
    removeFont: (String) -> Unit,
) {
    var fontsOpen by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val pickFont = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch { addFont(uri) }
    }
    val g = layout.screen("set", "g1")
    val s = data.settings
    val version = LocalContext.current.let { it.packageManager.getPackageInfo(it.packageName, 0).versionName ?: "" }

    Column(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState()),
    ) {
        TopBar("설정", onHome = onHome)
        Panel(pa = g.pa, radius = g.r.dp, padding = 12.dp, modifier = Modifier.fillMaxWidth()) {
            SectionLabel("화면")
            SettingRow("UI 스타일", "B 어두운 유리")
            SettingRow("글씨체", Fonts.label(s.appFont, data.customFonts), { fontsOpen = !fontsOpen })
            if (fontsOpen) {
                (Fonts.builtIn.map { it.key to it.label } + data.customFonts.map { FontKeys.custom(it.id) to it.name }).forEach { (key, label) ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { onSettings { it.copy(appFont = key) } }
                            .padding(start = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            (if (s.appFont == key) "● " else "○ ") + label + if (key == FontKeys.SYSTEM) " (폰 설정 따라가기)" else "",
                            fontSize = Size.body,
                            fontFamily = Fonts.family(key, data.customFonts),
                            modifier = Modifier.weight(1f),
                        )
                        if (key.startsWith("custom:")) Pill("빼기", { removeFont(key.removePrefix("custom:")) }, danger = true)
                    }
                }
                Pill("+ 내 글씨체 추가 (TTF·OTF)", {
                    pickFont.launch(arrayOf("font/ttf", "font/otf", "font/*", "application/x-font-ttf", "application/x-font-otf", "application/octet-stream"))
                })
            }
        }
        VGap(12.dp)
        Panel(pa = g.pa, radius = g.r.dp, padding = 12.dp, modifier = Modifier.fillMaxWidth()) {
            SectionLabel("나중 단계에서 들어와요")
            SettingRow("UI 스타일 C (스크랩 카드)", "다듬기 단계")
            SettingRow("라이브 배경화면", "6단계")
            SettingRow("D-day 알림", "다듬기 단계")
            SettingRow("백업·불러오기", "다듬기 단계")
        }
        VGap(12.dp)
        Text("D-day 박물관 $version", fontSize = Size.sub, color = Ink.faint, modifier = Modifier.padding(4.dp))
        Text("글씨체: Pretendard, 고운돋움, 나눔명조, 나눔손글씨 펜 (SIL Open Font License)", fontSize = Size.sub, color = Ink.faint, modifier = Modifier.padding(4.dp))
        VGap(24.dp)
    }
}

/** 아직 만들지 않은 탭: 몇 단계에서 들어오는지 알려 준다. */
@Composable
fun ComingSoonScreen(title: String, stage: String, what: String, onHome: () -> Unit) {
    Column(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp),
    ) {
        TopBar(title, onHome = onHome)
        Panel(modifier = Modifier.fillMaxWidth()) {
            Text("$stage 에서 만들어요", fontSize = Size.body18)
            VGap(6.dp)
            Text(what, fontSize = Size.sub, color = Ink.sub)
        }
    }
}
