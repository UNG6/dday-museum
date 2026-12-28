package com.ung6.ddaymuseum.ui.screens

import com.ung6.ddaymuseum.ui.rememberToday
import com.ung6.ddaymuseum.ui.rememberLeave
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ung6.ddaymuseum.data.Alert
import com.ung6.ddaymuseum.data.CountMode
import com.ung6.ddaymuseum.data.DDay
import com.ung6.ddaymuseum.data.Phrase
import com.ung6.ddaymuseum.data.Repeat
import com.ung6.ddaymuseum.logic.DDayCalc
import com.ung6.ddaymuseum.ui.Chip
import com.ung6.ddaymuseum.ui.ChipRow
import com.ung6.ddaymuseum.ui.Hint
import com.ung6.ddaymuseum.ui.Ink
import com.ung6.ddaymuseum.ui.Input
import com.ung6.ddaymuseum.ui.Panel
import com.ung6.ddaymuseum.ui.Pill
import com.ung6.ddaymuseum.ui.SectionLabel
import com.ung6.ddaymuseum.ui.Segmented
import com.ung6.ddaymuseum.ui.SettingRow
import com.ung6.ddaymuseum.ui.Size
import com.ung6.ddaymuseum.ui.Toggle
import com.ung6.ddaymuseum.ui.TopBar
import com.ung6.ddaymuseum.ui.VGap
import com.ung6.ddaymuseum.ui.inputColors
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

/** 문구 칸: 날 전 / 당일 / 지난 뒤. */
private enum class Slot(val label: String) { BEFORE("날 전"), ON("당일"), AFTER("지난 뒤") }

private const val CUSTOM = "\u0000custom"

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun DDayEditScreen(
    initial: DDay,
    isNew: Boolean,
    onCancel: () -> Unit,
    onSave: (DDay) -> Unit,
) {
    var name by rememberSaveable { mutableStateOf(initial.name) }
    var date by rememberSaveable { mutableStateOf(initial.date) }
    var start by rememberSaveable { mutableStateOf(initial.startDate) }
    var mode by rememberSaveable { mutableStateOf(initial.countMode) }
    var repeat by rememberSaveable { mutableStateOf(initial.repeat) }
    var phrase by remember { mutableStateOf(initial.phrase) }
    var alert by remember { mutableStateOf(initial.alert) }
    var slot by rememberSaveable { mutableStateOf(Slot.BEFORE) }
    var pick by remember { mutableStateOf<String?>(null) } // "date" | "start" | "time"
    // 새로 만들 때는 이름과 날짜만 보여 주고, 나머지는 '더 정하기'에 접어 둔다.
    var more by rememberSaveable { mutableStateOf(!isNew) }
    var dateSet by rememberSaveable { mutableStateOf(!isNew) }
    var need by remember { mutableStateOf<String?>(null) }

    val draft = initial.copy(
        name = name.trim(),
        date = date,
        startDate = start,
        countMode = mode,
        repeat = repeat,
        phrase = phrase,
        alert = alert,
    )
    val today = rememberToday()
    val v = DDayCalc.view(draft, today)
    val trySave = {
        when {
            name.isBlank() -> need = "이름을 적어 주세요."
            !dateSet -> { need = "날짜를 골라 주세요."; pick = "date" }
            else -> onSave(draft)
        }
    }
    val leave = rememberLeave(changed = draft != initial || dateSet == isNew, onSave = if (name.isNotBlank() && dateSet) ({ onSave(draft) }) else null, onLeave = onCancel)

    Column(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
            .padding(horizontal = 16.dp),
    ) {
        TopBar(if (isNew) "D-day 추가" else "D-day 고치기", onBack = leave) {
            Pill("저장", trySave, primary = true)
        }
        Column(Modifier.verticalScroll(rememberScrollState())) {
            need?.let { Text(it, fontSize = Size.body, color = Ink.danger, modifier = Modifier.padding(bottom = 8.dp)) }
            // 미리보기: 홈에 이렇게 보여요
            if (dateSet) Panel(pa = 0.28f, padding = 16.dp, modifier = Modifier.fillMaxWidth()) {
                Text("홈에 이렇게 보여요", fontSize = Size.badge, color = Ink.faint, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                Text(v.caption, fontSize = Size.body, color = Ink.sub, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                Text(v.label, fontSize = Size.hero, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center, maxLines = 2)
                Text(v.dateText, fontSize = Size.sub, color = Ink.sub, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            }
            if (dateSet) VGap(12.dp)
            Panel(pa = 0.28f, modifier = Modifier.fillMaxWidth()) {
                SectionLabel("무슨 날인가요?")
                Input(name, { name = it; need = null }, "예: 시험, 휴가, 생일")
                VGap(8.dp)
                SettingRow("날짜", if (dateSet) DDayCalc.dateText(LocalDate.parse(date)) else "골라 주세요", { pick = "date" })
                if (more) SettingRow("진행 막대 (시작일부터 몇 % 왔는지)", null) {
                    Toggle(start != null) { start = if (it) today.toString() else null }
                }
                start?.let { SettingRow("시작일", DDayCalc.dateText(LocalDate.parse(it)), { pick = "start" }) }
            }
            VGap(12.dp)

            // 알림
            Panel(pa = 0.28f, modifier = Modifier.fillMaxWidth()) {
                SettingRow("알림", null) { Toggle(alert.on) { alert = alert.copy(on = it) } }
                if (alert.on) {
                    SectionLabel("언제 알릴까요? (여러 개 고를 수 있어요)")
                    ChipRow {
                        listOf(0 to "당일", 1 to "1일 전", 3 to "3일 전", 7 to "7일 전", 30 to "30일 전").forEach { (n, l) ->
                            val on = n in alert.daysBefore
                            Chip(l, on, {
                                val next = if (on) alert.daysBefore - n else alert.daysBefore + n
                                alert = alert.copy(daysBefore = next.ifEmpty { listOf(0) }.sorted())
                            })
                        }
                    }
                    SettingRow("시간", alert.time, { pick = "time" })
                    SettingRow("알람처럼 크게 울리기", null) { Toggle(alert.loud) { alert = alert.copy(loud = it) } }
                    Hint("알림이 ${alert.daysBefore.size}번 와요. " + if (alert.loud) "무음이어도 알람 소리로 울려요." else "")
                }
            }
            VGap(12.dp)
            if (!more) {
                Panel(pa = 0.28f, modifier = Modifier.fillMaxWidth()) {
                    SettingRow("더 정하기", "반복 · 세는 방식 · 문구", { more = true })
                }
                Hint("지금 안 정해도 돼요. 나중에 언제든 고칠 수 있어요.")
                VGap(32.dp)
                return@Column
            }

            // 세는 방식: 예시를 같이 보여 준다
            Panel(pa = 0.28f, modifier = Modifier.fillMaxWidth()) {
                SectionLabel("어떻게 셀까요?")
                CountMode.entries.forEach { m ->
                    Radio(mode == m, countModeLabel(m), countModeExample(m)) { mode = m }
                }
                VGap(6.dp)
                SectionLabel("반복")
                ChipRow { Repeat.entries.forEach { r -> Chip(repeatLabel(r), repeat == r, { repeat = r }) } }
                if (repeat != Repeat.NONE) Hint("날짜가 지나면 다음 ${repeatLabel(repeat)} 같은 날로 다시 세요.")
            }
            VGap(12.dp)

            // 보이는 문구: 칸을 고르고, 실제 결과를 보며 고른다
            Panel(pa = 0.28f, modifier = Modifier.fillMaxWidth()) {
                SectionLabel("크게 보이는 글자")
                Segmented(Slot.entries.map { it.label }, slot.ordinal) { slot = Slot.entries[it] }
                VGap(8.dp)
                val sampleDiff = when (slot) {
                    Slot.BEFORE -> if (v.diff > 0) v.diff else 23L
                    Slot.ON -> 0L
                    Slot.AFTER -> if (v.diff < 0) v.diff else -5L
                }
                val cur = when (slot) { Slot.BEFORE -> phrase.before; Slot.ON -> phrase.on; Slot.AFTER -> phrase.after }
                fun setCur(t: String) {
                    phrase = when (slot) {
                        Slot.BEFORE -> phrase.copy(before = t)
                        Slot.ON -> phrase.copy(on = t)
                        Slot.AFTER -> phrase.copy(after = t)
                    }
                }
                val presets = when (slot) { Slot.BEFORE -> DDayCalc.beforePresets; Slot.ON -> DDayCalc.onPresets; Slot.AFTER -> DDayCalc.afterPresets }
                val defaultText = DDayCalc.phraseOrDefault(Phrase(), mode).let { when (slot) { Slot.BEFORE -> it.before; Slot.ON -> it.on; Slot.AFTER -> it.after } }
                val isCustom = cur.isNotBlank() && cur !in presets
                var customOpen by remember(slot) { mutableStateOf(isCustom) }
                Hint(
                    when (slot) {
                        Slot.BEFORE -> "날짜가 오기 전에 보이는 글자예요. (예: ${sampleDiff}일 남았을 때)"
                        Slot.ON -> "그날 당일에 보이는 글자예요."
                        Slot.AFTER -> "날짜가 지난 뒤에 보이는 글자예요. (예: ${-sampleDiff}일 지났을 때)"
                    },
                )
                Radio(cur.isBlank() && !customOpen, DDayCalc.sample(draft, defaultText, sampleDiff, today), "기본") { setCur(""); customOpen = false }
                presets.filter { it != defaultText }.forEach { p ->
                    Radio(cur == p && !customOpen, DDayCalc.sample(draft, p, sampleDiff, today), null) { setCur(p); customOpen = false }
                }
                Radio(customOpen, "직접 쓰기", null) { customOpen = true }
                if (customOpen) {
                    var tv by remember(slot) { mutableStateOf(TextFieldValue(cur.replace("{N}", "{날수}"))) }
                    OutlinedTextField(
                        value = tv,
                        onValueChange = { tv = it; setCur(it.text) },
                        placeholder = { Text("예: 시험까지 {날수}일, 힘내!", fontSize = Size.body, color = Ink.faint) },
                        singleLine = true,
                        textStyle = TextStyle(fontSize = Size.body, color = Ink.text),
                        colors = inputColors(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Hint("눌러서 넣기: 날짜에 맞춰 저절로 바뀌는 칸이에요.")
                    FlowRow(horizontalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)) {
                        DDayCalc.placeholderNames.forEach { (token, label) ->
                            Chip("+ $label", false, {
                                val t = tv.text.replaceRange(tv.selection.start, tv.selection.end, token)
                                tv = TextFieldValue(t, TextRange(tv.selection.start + token.length))
                                setCur(t)
                            }, outlined = true)
                        }
                    }
                    Text("→ " + DDayCalc.sample(draft, tv.text.ifBlank { defaultText }, sampleDiff, today), fontSize = Size.body18, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
                }
            }
            VGap(12.dp)

            VGap(32.dp)
        }
    }

    when (val which = pick) {
        "date", "start" -> {
            val cur = LocalDate.parse(if (which == "date") date else start ?: today.toString())
            // 아직 안 고른 날짜는 비워 둔다. 달만 넘기고 확인을 눌러 오늘로 저장되는 일을 막는다.
            val state = rememberDatePickerState(initialSelectedDateMillis = if (which == "date" && !dateSet) null else cur.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli())
            DatePickerDialog(
                onDismissRequest = { pick = null },
                confirmButton = {
                    TextButton({
                        state.selectedDateMillis?.let { ms ->
                            val picked = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate().toString()
                            if (which == "date") { date = picked; dateSet = true; need = null } else start = picked
                        }
                        pick = null
                    }, enabled = state.selectedDateMillis != null) { Text("확인", fontSize = Size.body) }
                },
                dismissButton = { TextButton({ pick = null }) { Text("취소", fontSize = Size.body) } },
            ) { DatePicker(state) }
        }
        "time" -> TimeDialog(alert.time, { alert = alert.copy(time = it) }) { pick = null }
        else -> Unit
    }
}

/** 시간 고르기 대화상자. "HH:mm" */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeDialog(value: String, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    val t = runCatching { LocalTime.parse(value) }.getOrDefault(LocalTime.of(9, 0))
    val state = rememberTimePickerState(t.hour, t.minute, is24Hour = false)
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton({ onPick("%02d:%02d".format(state.hour, state.minute)); onDismiss() }) { Text("확인", fontSize = Size.body) } },
        dismissButton = { TextButton(onDismiss) { Text("취소", fontSize = Size.body) } },
        text = { TimePicker(state) },
    )
}

/** 동그라미 고르기 줄: 큰 글자 + 작은 설명. */
@Composable
fun Radio(selected: Boolean, title: String, sub: String?, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(if (selected) "●" else "○", fontSize = Size.body18, color = if (selected) Ink.accent else Ink.faint, modifier = Modifier.padding(end = 10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = Size.body, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal)
            if (sub != null) Text(sub, fontSize = Size.sub, color = Ink.sub)
        }
    }
}

fun countModeExample(m: CountMode) = when (m) {
    CountMode.BASIC -> "D-23 → D-DAY → D+5 (시험, 여행)"
    CountMode.DAY1 -> "D-23 → 1일째 → 6일째 (사귄 날, 입사일)"
    CountMode.MONTHS -> "3개월 2일 남음 → D-DAY → 3개월 (긴 기간)"
}
