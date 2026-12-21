package com.ung6.ddaymuseum.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ung6.ddaymuseum.data.CountMode
import com.ung6.ddaymuseum.data.DDay
import com.ung6.ddaymuseum.data.Phrase
import com.ung6.ddaymuseum.data.Repeat
import com.ung6.ddaymuseum.logic.DDayCalc
import com.ung6.ddaymuseum.ui.Chip
import com.ung6.ddaymuseum.ui.Ink
import com.ung6.ddaymuseum.ui.Panel
import com.ung6.ddaymuseum.ui.Pill
import com.ung6.ddaymuseum.ui.SectionLabel
import com.ung6.ddaymuseum.ui.SettingRow
import com.ung6.ddaymuseum.ui.Size
import com.ung6.ddaymuseum.ui.Toggle
import com.ung6.ddaymuseum.ui.TopBar
import com.ung6.ddaymuseum.ui.VGap
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

private enum class Slot(val label: String, val hint: String) {
    BEFORE("날 전", "예: {이름}까지 {N}일, 힘내!"),
    ON("당일", "예: 오늘이야!"),
    AFTER("지난 뒤", "예: 탐정 {N}일차"),
}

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
    var before by remember { mutableStateOf(TextFieldValue(initial.phrase.before)) }
    var on by remember { mutableStateOf(TextFieldValue(initial.phrase.on)) }
    var after by remember { mutableStateOf(TextFieldValue(initial.phrase.after)) }
    var focused by remember { mutableStateOf(Slot.BEFORE) }
    var pick by remember { mutableStateOf<String?>(null) } // "date" | "start"

    val draft = initial.copy(
        name = name.trim().ifEmpty { "이름 없음" },
        date = date,
        startDate = start,
        countMode = mode,
        repeat = repeat,
        phrase = Phrase(before.text, on.text, after.text),
    )
    val today = LocalDate.now()
    val v = DDayCalc.view(draft, today)

    fun insert(token: String) {
        fun TextFieldValue.put() = TextFieldValue(
            text.replaceRange(selection.start, selection.end, token),
            TextRange(selection.start + token.length),
        )
        when (focused) {
            Slot.BEFORE -> before = before.put()
            Slot.ON -> on = on.put()
            Slot.AFTER -> after = after.put()
        }
    }

    fun setPreset(p: String) {
        val tv = TextFieldValue(p, TextRange(p.length))
        when (focused) {
            Slot.BEFORE -> before = tv
            Slot.ON -> on = tv
            Slot.AFTER -> after = tv
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
            .padding(horizontal = 16.dp),
    ) {
        TopBar(if (isNew) "D-day 추가" else "D-day 고치기", onBack = onCancel) {
            Pill("저장", { onSave(draft) }, primary = true)
        }
        Column(Modifier.verticalScroll(rememberScrollState())) {
            // 미리보기
            Panel(pa = 0.28f, padding = 16.dp, modifier = Modifier.fillMaxWidth()) {
                Text(v.caption, fontSize = Size.body, color = Ink.sub, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
                Text(v.label, fontSize = Size.hero, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center, maxLines = 2)
                Text(v.dateText, fontSize = Size.sub, color = Ink.sub, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
            }
            VGap(12.dp)
            Panel(pa = 0.28f, modifier = Modifier.fillMaxWidth()) {
                SectionLabel("이름")
                Field(name, { name = it }, "예: 2028 수능")
                VGap(8.dp)
                SettingRow("날짜", DDayCalc.dateText(LocalDate.parse(date)), { pick = "date" })
                SettingRow("시작일 (퍼센트·진행 막대)", null) {
                    Toggle(start != null) { start = if (it) today.toString() else null }
                }
                start?.let { SettingRow("시작일", DDayCalc.dateText(LocalDate.parse(it)), { pick = "start" }) }
            }
            VGap(12.dp)
            Panel(pa = 0.28f, modifier = Modifier.fillMaxWidth()) {
                SectionLabel("세는 방식")
                FlowRow {
                    CountMode.entries.forEach { m -> Chip(countModeLabel(m), mode == m, { mode = m }); Gap() }
                }
                VGap(6.dp)
                SectionLabel("반복")
                FlowRow {
                    Repeat.entries.forEach { r -> Chip(repeatLabel(r), repeat == r, { repeat = r }); Gap() }
                }
            }
            VGap(12.dp)
            Panel(pa = 0.28f, modifier = Modifier.fillMaxWidth()) {
                SectionLabel("표시 문구 (비워 두면 기본 문구)")
                val defaults = DDayCalc.phraseOrDefault(Phrase(), mode)
                PhraseField(Slot.BEFORE, before, { before = it }, defaults.before) { focused = Slot.BEFORE }
                PhraseField(Slot.ON, on, { on = it }, defaults.on) { focused = Slot.ON }
                PhraseField(Slot.AFTER, after, { after = it }, defaults.after) { focused = Slot.AFTER }
                VGap(6.dp)
                Text("'${focused.label}' 칸에 넣기", fontSize = Size.sub, color = Ink.sub)
                SectionLabel("자리표")
                FlowRow { DDayCalc.placeholders.forEach { Chip(it, false, { insert(it) }); Gap() } }
                SectionLabel("기본 문구")
                FlowRow { DDayCalc.presets.forEach { Chip(it, false, { setPreset(it) }); Gap() } }
            }
            VGap(32.dp)
        }
    }

    pick?.let { which ->
        val cur = LocalDate.parse(if (which == "date") date else start ?: today.toString())
        val state = rememberDatePickerState(initialSelectedDateMillis = cur.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli())
        DatePickerDialog(
            onDismissRequest = { pick = null },
            confirmButton = {
                TextButton({
                    state.selectedDateMillis?.let { ms ->
                        val picked = Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate().toString()
                        if (which == "date") date = picked else start = picked
                    }
                    pick = null
                }) { Text("확인", fontSize = Size.body) }
            },
            dismissButton = { TextButton({ pick = null }) { Text("취소", fontSize = Size.body) } },
        ) { DatePicker(state) }
    }
}

@Composable
private fun Gap() = Row(Modifier.padding(end = 6.dp)) {}

@Composable
private fun Field(value: String, onChange: (String) -> Unit, hint: String) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        placeholder = { Text(hint, fontSize = Size.body, color = Ink.faint) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        textStyle = androidx.compose.ui.text.TextStyle(fontSize = Size.body, color = Ink.text),
        colors = fieldColors(),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun PhraseField(slot: Slot, value: TextFieldValue, onChange: (TextFieldValue) -> Unit, default: String, onFocus: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 4.dp)) {
        Text(slot.label, fontSize = Size.sub, color = Ink.sub, modifier = Modifier.padding(end = 10.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onChange,
            placeholder = { Text("기본: $default", fontSize = Size.sub, color = Ink.faint) },
            singleLine = true,
            textStyle = androidx.compose.ui.text.TextStyle(fontSize = Size.body, color = Ink.text),
            colors = fieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { if (it.isFocused) onFocus() },
        )
    }
}

@Composable
fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = Ink.accent,
    unfocusedBorderColor = Ink.faint,
    cursorColor = Ink.text,
    focusedTextColor = Ink.text,
    unfocusedTextColor = Ink.text,
)
