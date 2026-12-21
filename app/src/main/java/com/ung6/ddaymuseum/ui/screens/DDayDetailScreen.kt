package com.ung6.ddaymuseum.ui.screens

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
import com.ung6.ddaymuseum.data.Appear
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
    CountMode.BASIC -> "기본 (D-)"
    CountMode.DAY1 -> "당일을 1일로"
    CountMode.MONTHS -> "주·개월 단위"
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
) {
    val v = DDayCalc.view(d, LocalDate.now())
    val isRep = d.id == data.representativeId
    var confirm by remember { mutableStateOf(false) }
    val card = layout.screen("ddv", "card")
    val info = layout.screen("ddv", "info")
    val family = Fonts.family(d.decor.text.font.ifEmpty { data.settings.appFont }, data.customFonts)

    Column(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 16.dp)
            .verticalScroll(rememberScrollState()),
    ) {
        TopBar("D-day", onBack = onBack) { Pill("편집", onEdit) }
        Panel(pa = card.pa, radius = card.r.dp, padding = 16.dp, modifier = Modifier.fillMaxWidth()) {
            if (isRep) { Badge("대표"); VGap(6.dp) }
            if (d.hidden) { Badge("숨김", light = false); VGap(6.dp) }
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
            SettingRow("표시 문구", phraseSummary(d), onEdit)
            SettingRow("알림", "다듬기 단계에서")
            SettingRow("꾸미기", decorSummary(d), onDecorate)
            SettingRow("쓰이는 곳", if (isRep) "홈" else "목록만")
        }
        VGap(12.dp)
        FlowRow {
            if (!isRep && !d.hidden) Pill("대표로 두기", onRepresentative, primary = true)
            Pill(if (d.hidden) "다시 보이기" else "숨기기", { onHidden(!d.hidden) })
            Pill("삭제", { confirm = true }, danger = true)
        }
        VGap(24.dp)
    }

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
    return if (p.before.isBlank() && p.on.isBlank() && p.after.isBlank()) "기본" else listOf(p.before, p.on, p.after).firstOrNull { it.isNotBlank() } ?: "기본"
}

private fun decorSummary(d: DDay): String {
    val bg = when (d.decor.bg.type) {
        BgType.NONE -> "배경 없음"
        BgType.COLOR -> "단색"
        BgType.GRADIENT -> "그라데이션"
        BgType.IMAGE -> "사진"
        BgType.GIF -> "GIF"
        BgType.VIDEO -> "영상"
    }
    val motion = if (d.decor.motion.appear == Appear.NONE) "모션 없음" else "모션"
    return "$bg · 글씨 · $motion"
}
