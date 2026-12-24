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
    onGallery: () -> Unit = {},
    onBackup: suspend (Uri) -> Unit = {},
    onRestore: suspend (Uri) -> Unit = {},
    askNotify: () -> Unit = {},
) {
    var fontsOpen by remember { mutableStateOf(false) }
    var wpOpen by remember { mutableStateOf(false) }
    var restoreAsk by remember { mutableStateOf<Uri?>(null) }
    var msg by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    val pickFont = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch { addFont(uri) }
    }
    val backup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { uri ->
        if (uri != null) scope.launch { msg = runCatching { onBackup(uri) }.fold({ "백업했어요." }, { "백업하지 못했어요: ${it.message}" }) }
    }
    val restore = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> if (uri != null) restoreAsk = uri }
    val g = layout.screen("set", "g1")
    val s = data.settings
    val version = ctx.let { it.packageManager.getPackageInfo(it.packageName, 0).versionName ?: "" }

    @Composable
    fun Group(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
        Panel(pa = g.pa, radius = g.r.dp, padding = 12.dp, modifier = Modifier.fillMaxWidth(), content = content)
        VGap(12.dp)
    }

    Column(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState()),
    ) {
        TopBar("설정", onHome = onHome)
        Group {
            SectionLabel("화면")
            Text("UI 스타일", fontSize = Size.body, modifier = Modifier.padding(top = 4.dp))
            com.ung6.ddaymuseum.ui.ChipRow {
                com.ung6.ddaymuseum.ui.Chip("B 어두운 유리", s.uiStyle != "C", { onSettings { it.copy(uiStyle = "B") } })
                com.ung6.ddaymuseum.ui.Chip("C 스크랩 카드", s.uiStyle == "C", { onSettings { it.copy(uiStyle = "C") } })
            }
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
        Group {
            SectionLabel("알림")
            SettingRow("알림 받기", null) { com.ung6.ddaymuseum.ui.Toggle(s.notify) { on -> onSettings { it.copy(notify = on) }; if (on) askNotify() } }
            com.ung6.ddaymuseum.ui.Hint("D-day마다 '고치기 → 알림'에서 언제 알릴지 정해요. 일정은 일정 화면에서.")
            if (!com.ung6.ddaymuseum.system.Alarms.canNotify(ctx)) Pill("알림 허용하기", askNotify, primary = true)
            SettingRow("새 영상 확인 간격", "${s.newsEveryHours}시간마다", {
                val next = listOf(1, 3, 6, 12, 24).let { l -> l[(l.indexOf(s.newsEveryHours) + 1) % l.size] }
                onSettings { it.copy(newsEveryHours = next) }
            })
        }
        Group {
            SectionLabel("홈 화면 밖에서 보기")
            SettingRow("위젯", "폰 홈 화면을 길게 눌러 추가")
            com.ung6.ddaymuseum.ui.Hint("폰 홈 화면 빈 곳을 길게 누름 → 위젯 → 'D-day 박물관'. 놓을 때 어떤 D-day를 띄울지 고르고, 크기도 바꿀 수 있어요.")
            val wpD = com.ung6.ddaymuseum.system.Render.pick(data, s.wallpaperDDay)
            SettingRow("라이브 배경화면에 띄울 D-day", if (s.wallpaperDDay.isEmpty()) "홈 큰 칸과 같게" else wpD?.name ?: "-", { wpOpen = !wpOpen })
            if (wpOpen) {
                Radio(s.wallpaperDDay.isEmpty(), "홈 큰 칸과 같게", null) { onSettings { it.copy(wallpaperDDay = "") } }
                data.ddays.forEach { d -> Radio(s.wallpaperDDay == d.id, d.name, null) { onSettings { it.copy(wallpaperDDay = d.id) } } }
            }
            Pill("라이브 배경화면으로 설정", {
                val i = android.content.Intent(android.app.WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
                    .putExtra(android.app.WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, android.content.ComponentName(ctx, com.ung6.ddaymuseum.system.DDayWallpaper::class.java))
                runCatching { ctx.startActivity(i) }.onFailure {
                    runCatching { ctx.startActivity(android.content.Intent(android.app.WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)) }
                }
            }, primary = true)
            com.ung6.ddaymuseum.ui.Hint("그 D-day의 꾸민 배경(사진·GIF·영상)과 글자가 바탕화면에 나와요. 영상은 소리 없이, 모션 없이 나와요.")
        }
        Group {
            SectionLabel("저장 공간·백업")
            SettingRow("미니 갤러리 (올린 파일·용량)", "열기", onGallery)
            SettingRow("백업 파일 만들기", "zip", { backup.launch("dday-museum-backup-${java.time.LocalDate.now()}.zip") })
            SettingRow("백업에서 되돌리기", "파일 고르기", { restore.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) })
            com.ung6.ddaymuseum.ui.Hint("D-day·꾸미기·달력·박물관·사진·영상·글씨체가 zip 하나에 들어가요. 새 폰으로 옮길 때 써요.")
            msg?.let { Text(it, fontSize = Size.sub, color = Ink.accent) }
        }
        Text("D-day 박물관 $version", fontSize = Size.sub, color = Ink.faint, modifier = Modifier.padding(4.dp))
        Text("글씨체: Pretendard, 고운돋움, 나눔명조, 나눔손글씨 펜 (SIL Open Font License)", fontSize = Size.sub, color = Ink.faint, modifier = Modifier.padding(4.dp))
        VGap(24.dp)
    }

    restoreAsk?.let { uri ->
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { restoreAsk = null },
            title = { Text("백업에서 되돌릴까요?", fontSize = Size.body18) },
            text = { Text("지금 앱에 있는 D-day·달력·박물관이 백업 내용으로 바뀌어요.", fontSize = Size.sub) },
            confirmButton = {
                androidx.compose.material3.TextButton({
                    restoreAsk = null
                    scope.launch { msg = runCatching { onRestore(uri) }.fold({ "되돌렸어요." }, { "되돌리지 못했어요: ${it.message}" }) }
                }) { Text("되돌리기", color = Ink.danger, fontSize = Size.body) }
            },
            dismissButton = { androidx.compose.material3.TextButton({ restoreAsk = null }) { Text("취소", fontSize = Size.body) } },
        )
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
