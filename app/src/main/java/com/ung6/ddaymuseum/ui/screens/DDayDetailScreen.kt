package com.ung6.ddaymuseum.ui.screens

import com.ung6.ddaymuseum.ui.rememberNotifyBlocked
import com.ung6.ddaymuseum.ui.HGap
import com.ung6.ddaymuseum.ui.rememberToday
import com.ung6.ddaymuseum.ui.rememberPanelFloor
import com.ung6.ddaymuseum.ui.SectionLabel
import com.ung6.ddaymuseum.ui.LocalPanelFloor
import com.ung6.ddaymuseum.ui.Hint
import com.ung6.ddaymuseum.ui.BackgroundLayer
import com.ung6.ddaymuseum.system.Phone
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ung6.ddaymuseum.data.AppData
import com.ung6.ddaymuseum.data.BgType
import com.ung6.ddaymuseum.data.CountMode
import com.ung6.ddaymuseum.data.DDay
import com.ung6.ddaymuseum.data.Repeat
import com.ung6.ddaymuseum.logic.DDayCalc
import com.ung6.ddaymuseum.ui.Badge
import com.ung6.ddaymuseum.ui.Fonts
import com.ung6.ddaymuseum.ui.Ink
import com.ung6.ddaymuseum.ui.LayoutSpec
import com.ung6.ddaymuseum.ui.Panel
import com.ung6.ddaymuseum.ui.Pill
import com.ung6.ddaymuseum.ui.SettingRow
import com.ung6.ddaymuseum.ui.Size
import com.ung6.ddaymuseum.ui.TopBar
import com.ung6.ddaymuseum.ui.VGap
import java.time.LocalDate

fun countModeLabel(m: CountMode) = when (m) {
    CountMode.BASIC -> "기본 (D-23, D+5)"
    CountMode.DAY1 -> "당일을 1일로 (100일째)"
    CountMode.MONTHS -> "개월로 (3개월 2일)"
}

fun repeatLabel(r: Repeat) = when (r) {
    Repeat.NONE -> "반복 안 함"
    Repeat.YEARLY -> "매년"
    Repeat.MONTHLY -> "매월"
    Repeat.WEEKLY -> "매주"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DDayDetailScreen(
    d: DDay,
    data: AppData,
    layout: LayoutSpec,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDecorate: () -> Unit,
    onRepresentative: () -> Unit,
    onHidden: (Boolean) -> Unit,
    onDelete: () -> Unit,
    onWallpaper: () -> Unit = {},
    onNotify: () -> Unit = {},
) {
    val v = DDayCalc.view(d, rememberToday())
    val ctx = LocalContext.current
    val floor = rememberPanelFloor(d.decor.bg)
    val blocked = rememberNotifyBlocked()
    var pinHelp by remember { mutableStateOf(false) }
    val isRep = d.id == data.representativeId
    var confirm by remember { mutableStateOf(false) }
    val card = layout.screen("ddv", "card")
    val info = layout.screen("ddv", "info")
    val family = Fonts.family(d.decor.text.font.ifEmpty { data.settings.appFont }, data.customFonts)

    CompositionLocalProvider(LocalPanelFloor provides floor) { Box(Modifier.fillMaxSize()) {
    BackgroundLayer(d.decor.bg, muted = true)
    Column(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState()),
    ) {
        // 사진 위에서도 제목과 버튼이 읽히게 칸에 담는다.
        if (d.decor.bg.type == BgType.NONE) TopBar("D-day", onBack = onBack) { Pill("편집", onEdit) }
        else { VGap(6.dp); Panel(pa = card.pa, radius = card.r.dp, padding = 0.dp, modifier = Modifier.fillMaxWidth()) { TopBar("D-day", onBack = onBack) { Pill("편집", onEdit); HGap(8.dp) } }; VGap(10.dp) }
        Panel(pa = card.pa, radius = card.r.dp, padding = 16.dp, modifier = Modifier.fillMaxWidth()) {
            if (d.hidden) { Badge("숨김 (목록에서 안 보여요)", light = false); VGap(6.dp) }
            Text(d.name, fontSize = Size.body18)
            Text(v.label, fontSize = Size.hero, fontWeight = FontWeight.Bold, fontFamily = family, lineHeight = 70.sp)
            Text(v.dateText, fontSize = Size.sub, color = Ink.sub)
            v.percent?.let { pct ->
                VGap(12.dp)
                Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(Ink.chip)) {
                    Box(Modifier.fillMaxWidth(pct / 100f).height(6.dp).clip(RoundedCornerShape(3.dp)).background(Ink.chipOn))
                }
                VGap(6.dp)
                Text("시작일부터 $pct% 지났어요", fontSize = Size.sub, color = Ink.sub)
            }
        }
        VGap(12.dp)
        Panel(pa = info.pa, radius = info.r.dp, padding = 12.dp, modifier = Modifier.fillMaxWidth()) {
            SettingRow("세는 방식", countModeLabel(d.countMode) + if (d.repeat != Repeat.NONE) " · ${repeatLabel(d.repeat)}" else "", onEdit)
            SettingRow("크게 보이는 글자", phraseSummary(d), onEdit)
            SettingRow("알림", alertSummary(d), onEdit)
            // 알림을 켰는데 올 수 없는 상태면 여기서 바로 알려 준다.
            if (d.alert.on && (blocked || !data.settings.notify)) {
                Text(if (blocked) "폰에서 이 앱의 알림이 막혀 있어서 알림이 안 와요." else "설정에서 알림을 모두 꺼 두어서 알림이 안 와요.", fontSize = Size.sub, color = Ink.danger)
                Pill("알림 켜기", onNotify, primary = true)
            }
        }
        VGap(12.dp)
        Panel(pa = info.pa, radius = info.r.dp, padding = 12.dp, modifier = Modifier.fillMaxWidth()) {
            SectionLabel("어디에 띄울까요?")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (isRep && !d.hidden) Pill("앱 홈에 떠 있어요 ✓", {}) else if (!d.hidden) Pill("앱 홈에 크게", onRepresentative, primary = true)
                Pill("폰 위젯", { if (!Phone.pinWidget(ctx, d.id)) pinHelp = true })
                Pill("폰 배경화면", onWallpaper)
            }
            if (pinHelp) Hint("폰 홈 화면의 빈 곳을 길게 누름 → 위젯 → 'D-day 박물관'을 골라 주세요.")
        }
        VGap(12.dp)
        Panel(pa = info.pa, radius = info.r.dp, padding = 12.dp, modifier = Modifier.fillMaxWidth()) { FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Pill("배경·글씨 꾸미기", onDecorate, primary = d.decor.bg.type == BgType.NONE)
            Pill(if (d.hidden) "다시 보이기" else "숨기기", { onHidden(!d.hidden) })
            Pill("지우기", { confirm = true }, danger = true)
        } }
        VGap(24.dp)
    }
    } }

    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { Text("'${d.name}'을(를) 지울까요?", fontSize = Size.body18) },
            text = { Text("꾸민 배경과 글씨도 같이 지워져요. 되돌릴 수 없어요.", fontSize = Size.sub) },
            confirmButton = { TextButton({ confirm = false; onDelete() }) { Text("지우기", color = Ink.danger, fontSize = Size.body) } },
            dismissButton = { TextButton({ confirm = false }) { Text("취소", fontSize = Size.body) } },
        )
    }
}

private fun phraseSummary(d: DDay): String {
    val p = d.phrase
    return if (p.before.isBlank() && p.on.isBlank() && p.after.isBlank()) "기본" else "직접 고름"
}

private fun alertSummary(d: DDay): String {
    val a = d.alert
    if (!a.on) return "끔"
    val days = a.daysBefore.joinToString(", ") { if (it == 0) "당일" else "${it}일 전" }
    return (if (a.daysBefore.size > 1) "${a.daysBefore.size}번 · " else "") + "$days ${a.time}" + if (a.loud) " · 알람" else ""
}

