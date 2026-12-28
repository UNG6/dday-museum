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
    canUndoRestore: Boolean = false,
    onUndoRestore: () -> Unit = {},
    onGuide: () -> Unit = {},
) {
    var canUndo by remember { mutableStateOf(canUndoRestore) }
    var pinHelp by remember { mutableStateOf(false) }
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
        Group { SettingRow("사용법 보기", "처음이라면 여기부터", onGuide) }
        Group {
            SectionLabel("화면")
            Text("앱 색", fontSize = Size.body, modifier = Modifier.padding(top = 4.dp))
            com.ung6.ddaymuseum.ui.ChipRow {
                com.ung6.ddaymuseum.ui.Chip("어두운 유리", s.uiStyle != "C", { onSettings { it.copy(uiStyle = "B") } })
                com.ung6.ddaymuseum.ui.Chip("밝은 종이", s.uiStyle == "C", { onSettings { it.copy(uiStyle = "C") } })
            }
            SettingRow("홈에 다가오는 D-day 보이기", null) { com.ung6.ddaymuseum.ui.Toggle(s.homeList) { on -> onSettings { it.copy(homeList = on) } } }
            SettingRow("홈에 이번 달 달력 보이기", null) { com.ung6.ddaymuseum.ui.Toggle(s.homeCalendar) { on -> onSettings { it.copy(homeCalendar = on) } } }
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
            com.ung6.ddaymuseum.ui.Hint("D-day마다 '편집 → 알림'에서 언제 알릴지 정해요. 일정은 일정 화면에서.")
            if (com.ung6.ddaymuseum.ui.rememberNotifyBlocked()) {
                Text("폰에서 이 앱의 알림이 막혀 있어요.", fontSize = Size.sub, color = Ink.danger)
                Pill("폰 설정에서 켜기", { com.ung6.ddaymuseum.system.Phone.openNotifySettings(ctx) }, primary = true)
            }
            SettingRow("새 영상 확인 간격", "${s.newsEveryHours}시간마다", {
                val next = listOf(1, 3, 6, 12, 24).let { l -> l[(l.indexOf(s.newsEveryHours) + 1) % l.size] }
                onSettings { it.copy(newsEveryHours = next) }
            })
        }
        Group {
            SectionLabel("홈 화면 밖에서 보기")
            Pill("위젯 놓기", { if (!com.ung6.ddaymuseum.system.Phone.pinWidget(ctx, "")) pinHelp = true })
            com.ung6.ddaymuseum.ui.Hint(if (pinHelp) "폰 홈 화면의 빈 곳을 길게 누름 → 위젯 → 'D-day 박물관'을 골라 주세요." else "놓은 뒤 길게 누르면 크기를 바꾸고, 다른 D-day로 바꿀 수 있어요.")
            Text("위젯 글자 자리", fontSize = Size.body)
            com.ung6.ddaymuseum.ui.ChipRow {
                listOf("auto" to "알아서", "top" to "위", "mid" to "가운데", "bottom" to "아래").forEach { (k, l) ->
                    com.ung6.ddaymuseum.ui.Chip(l, s.widgetText == k, { onSettings { it.copy(widgetText = k) } })
                }
            }
            com.ung6.ddaymuseum.ui.Hint("'알아서'는 사진·영상 배경이면 아래에, 아니면 가운데에 놓아요.")
            val wpD = com.ung6.ddaymuseum.system.Render.pick(data, s.wallpaperDDay)
            SettingRow("배경화면에 띄울 D-day", if (s.wallpaperDDay.isEmpty()) "앱 홈과 같게" else wpD?.name ?: "-", { wpOpen = !wpOpen })
            if (wpOpen) {
                Radio(s.wallpaperDDay.isEmpty(), "앱 홈과 같게", null) { onSettings { it.copy(wallpaperDDay = "") } }
                data.ddays.forEach { d -> Radio(s.wallpaperDDay == d.id, d.name, null) { onSettings { it.copy(wallpaperDDay = d.id) } } }
            }
            Pill("폰 배경화면으로", { com.ung6.ddaymuseum.system.Phone.openWallpaper(ctx) }, primary = true)
            com.ung6.ddaymuseum.ui.Hint("그 D-day의 꾸민 배경과 글자가 나와요. 영상도 움직이고, 소리는 안 나요.")
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("배경화면 글자 높이", fontSize = Size.body, modifier = Modifier.weight(1f))
                Text(if (s.wallpaperTextY == 0f) "기본" else "위에서 ${(s.wallpaperTextY * 100).toInt()}%", fontSize = Size.sub, color = Ink.sub)
            }
            var y by remember(s.wallpaperTextY) { mutableStateOf(if (s.wallpaperTextY == 0f) 0.2f else s.wallpaperTextY) }
            androidx.compose.material3.Slider(y, { y = it }, valueRange = 0.05f..0.8f, onValueChangeFinished = { onSettings { it.copy(wallpaperTextY = y) } })
            com.ung6.ddaymuseum.ui.Hint("잠금 화면 시계와 겹치면 내려 보세요.")
        }
        Group {
            SectionLabel("저장 공간·백업")
            SettingRow("올린 사진·영상과 용량", "열기", onGallery)
            SettingRow("일주일마다 저절로 백업", null) { com.ung6.ddaymuseum.ui.Toggle(s.autoBackup) { on -> onSettings { it.copy(autoBackup = on) } } }
            val auto = remember { com.ung6.ddaymuseum.system.AutoBackup.info(ctx) }
            com.ung6.ddaymuseum.ui.Hint(
                when {
                    !s.autoBackup -> "꺼져 있어요. 앱을 지우면 만든 게 모두 없어져요."
                    auto.error != null -> "지난번 백업을 못 했어요: ${auto.error}. 내일 다시 해 볼게요."
                    auto.at == 0L -> "D-day를 만들면 하루 안에 첫 백업을 해요."
                    else -> "마지막 백업 ${com.ung6.ddaymuseum.logic.DDayCalc.dateText(java.time.Instant.ofEpochMilli(auto.at).atZone(java.time.ZoneId.systemDefault()).toLocalDate())}"
                } + "\n있는 곳: ${com.ung6.ddaymuseum.system.AutoBackup.WHERE} (최근 2개)",
            )
            SettingRow("지금 백업하기", "파일로 저장", { backup.launch("dday-museum-backup-${java.time.LocalDate.now()}.zip") })
            SettingRow("백업에서 되돌리기", "파일 고르기", { restore.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) })
            com.ung6.ddaymuseum.ui.Hint("D-day·꾸미기·달력·박물관·사진·영상·글씨체가 zip 하나에 들어가요. 새 폰으로 옮길 때도 써요.")
            if (canUndo) SettingRow("되돌리기 취소", "바로 전 상태로", { onUndoRestore(); canUndo = false; msg = "되돌리기 전으로 돌아왔어요." })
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
                    scope.launch { msg = runCatching { onRestore(uri) }.fold({ canUndo = true; "되돌렸어요." }, { "되돌리지 못했어요: ${it.message}" }) }
                }) { Text("되돌리기", color = Ink.danger, fontSize = Size.body) }
            },
            dismissButton = { androidx.compose.material3.TextButton({ restoreAsk = null }) { Text("취소", fontSize = Size.body) } },
        )
    }
}
