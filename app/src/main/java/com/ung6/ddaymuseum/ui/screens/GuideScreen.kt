package com.ung6.ddaymuseum.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.ui.draw.rotate
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ung6.ddaymuseum.ui.Icon
import com.ung6.ddaymuseum.ui.Ink
import com.ung6.ddaymuseum.ui.LineIcon
import com.ung6.ddaymuseum.ui.Pill
import com.ung6.ddaymuseum.ui.Size
import com.ung6.ddaymuseum.ui.VGap
import kotlinx.coroutines.launch

private class Page(val title: String, val lines: List<String>, val art: @Composable () -> Unit)

/** 사용법. 처음 켰을 때 한 번 나오고, 설정에서 다시 볼 수 있다. */
@Composable
fun GuideScreen(hasDDay: Boolean, onClose: () -> Unit, onAdd: () -> Unit, startPage: Int = 0, onRestore: () -> Unit = {}) {
    val pages = listOf(
        Page("날짜만 정하면 끝", listOf("이름과 날짜를 정하면 D-day가 만들어져요.", "알림도 바로 켤 수 있고, 반복은 '더 정하기'에 있어요.")) { ArtAdd() },
        Page("내 사진 위에 띄워요", listOf("홈에서 '꾸미기'를 누르고 사진·GIF·영상을 골라요.", "사진도 글자도 끌어서 옮기고, 두 손가락으로 키워요.")) { ArtDecorate() },
        Page("폰 화면에도", listOf("D-day를 열면 위젯·배경화면 버튼이 있어요.", "위젯은 밤 12시에 저절로 바뀌어요.")) { ArtPhone() },
        Page("좋아하는 걸 모아요", listOf("달력에는 받은 달력 그림을 넣을 수 있어요.", "유튜브에서 '공유 → D-day 박물관'을 누르면 좋아하는 부분만 모아 볼 수 있어요.")) { ArtCollect() },
        Page("알아 두면 편해요", listOf("홈에서 빈 곳을 두 번 누르면 배경만 보여요.", "목록의 ≡ 를 길게 눌러 끌면 순서가 바뀌어요.", "일주일마다 폰의 다운로드 폴더에 저절로 백업돼요.")) { ArtTips() },
    )
    val state = rememberPagerState(startPage) { pages.size }
    val scope = rememberCoroutineScope()
    BackHandler { if (state.currentPage == 0) onClose() else scope.launch { state.animateScrollToPage(state.currentPage - 1) } }
    val last = state.currentPage == pages.lastIndex
    Column(Modifier.fillMaxSize().background(Ink.bg).windowInsetsPadding(WindowInsets.safeDrawing).padding(horizontal = 24.dp)) {
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.End) {
            if (!last) Pill("건너뛰기", onClose) else Box(Modifier.height(48.dp))
        }
        HorizontalPager(state, Modifier.weight(1f)) { i ->
            val p = pages[i]
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                VGap(16.dp)
                Box(Modifier.fillMaxWidth().height(330.dp), contentAlignment = Alignment.Center) { p.art() }
                VGap(20.dp)
                Text(p.title, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                VGap(12.dp)
                p.lines.forEach { Text(it, fontSize = Size.body, lineHeight = 24.sp, color = Ink.sub, textAlign = TextAlign.Center, modifier = Modifier.padding(bottom = 6.dp)) }
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = 12.dp), horizontalArrangement = Arrangement.Center) {
            pages.indices.forEach { i -> Box(Modifier.padding(4.dp).size(8.dp).clip(CircleShape).background(if (i == state.currentPage) Ink.text else Ink.chip)) }
        }
        val label = if (!last) "다음" else if (hasDDay) "시작하기" else "첫 D-day 만들기"
        Pill(label, { if (!last) scope.launch { state.animateScrollToPage(state.currentPage + 1) } else if (hasDDay) onClose() else onAdd() }, primary = true, modifier = Modifier.fillMaxWidth(), wide = true)
        if (last && !hasDDay) Pill("전에 쓰던 백업 불러오기", onRestore, modifier = Modifier.fillMaxWidth(), wide = true)
        if (last && !hasDDay) Text("백업 파일은 ${com.ung6.ddaymuseum.system.AutoBackup.WHERE}에 있어요.", fontSize = Size.sub, color = Ink.sub, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
        VGap(16.dp)
    }
}

// ---------- 그림 (앱 화면을 작게 흉내 낸 것) ----------

private val sky = Brush.verticalGradient(listOf(Color(0xFF6FA8DC), Color(0xFFFFB7C5), Color(0xFF7A5CFF)))

@Composable
private fun PhoneFrame(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.width(160.dp).height(320.dp).clip(RoundedCornerShape(24.dp)).background(sky).border(4.dp, Color(0xFF3A3746), RoundedCornerShape(24.dp)).padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally, content = content,
    )
}

@Composable
private fun Mini(caption: String, label: String) {
    Text(caption, fontSize = 12.sp, color = Color.White)
    Text(label, fontSize = 34.sp, fontWeight = FontWeight.Bold, color = Color.White)
}

@Composable
private fun Card(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) =
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Ink.chip).padding(16.dp), content = content)

@Composable
private fun ArtAdd() {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Card { Text("무슨 날인가요?", fontSize = Size.sub, color = Ink.sub); Text("여름 휴가", fontSize = Size.body18) }
        VGap(8.dp)
        Card { Row { Text("날짜", fontSize = Size.body, modifier = Modifier.weight(1f)); Text("8월 1일 토요일", fontSize = Size.body) } }
        VGap(14.dp)
        Box(Modifier.rotate(90f)) { LineIcon(Icon.NEXT, Ink.faint, 22.dp) }
        Text("여름 휴가까지", fontSize = Size.body, modifier = Modifier.padding(top = 10.dp))
        Text("D-23", fontSize = 56.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun ArtDecorate() = PhoneFrame {
    VGap(20.dp); Mini("여름 휴가까지", "D-23"); VGap(12.dp)
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color(0x55000000)).padding(8.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
        listOf(Icon.HOURGLASS, Icon.CALENDAR, Icon.MUSEUM).forEach { LineIcon(it, Color(0x88FFFFFF), 18.dp) }
        Box(Modifier.clip(CircleShape).background(Color.White).padding(4.dp)) { LineIcon(Icon.BRUSH, Color(0xFF16141C), 18.dp) }
    }
}

@Composable
private fun ArtPhone() = Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
    PhoneFrame { Text("9:41", fontSize = 30.sp, color = Color.White); VGap(60.dp); Mini("여름 휴가까지", "D-23") }
    PhoneFrame {
        VGap(14.dp)
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0x66000000)).padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) { Mini("여름 휴가까지", "D-23") }
        VGap(20.dp)
        repeat(3) { Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), horizontalArrangement = Arrangement.SpaceEvenly) { repeat(4) { Box(Modifier.size(22.dp).clip(RoundedCornerShape(7.dp)).background(Color(0x66FFFFFF))) } } }
    }
}

@Composable
private fun ArtCollect() = Column {
    Box(Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(12.dp)).background(sky).padding(14.dp), contentAlignment = Alignment.BottomCenter) {
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(Color(0x66000000)).padding(8.dp)) {
            for (r in 0..3) Row(Modifier.fillMaxWidth()) { for (c in 1..7) Text("${r * 7 + c}", fontSize = 12.sp, color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.weight(1f).padding(vertical = 3.dp)) }
        }
    }
    VGap(12.dp)
    Card {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(84.dp, 50.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFFE53935)), contentAlignment = Alignment.Center) { LineIcon(Icon.PLAY, Color.White, 26.dp) }
            Column(Modifier.padding(start = 12.dp)) { Text("제일 좋은 장면", fontSize = Size.body, fontWeight = FontWeight.SemiBold); Text("8:31–8:52만 반복", fontSize = Size.sub, color = Ink.sub) }
        }
    }
}

@Composable
private fun ArtTips() = Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    listOf(Icon.EXPAND to "빈 곳 두 번 누르기 → 배경만", Icon.HANDLE to "길게 눌러 끌기 → 순서 바꾸기", Icon.CHECK to "저절로 백업").forEach { (i, t) ->
        Card { Row(verticalAlignment = Alignment.CenterVertically) { LineIcon(i, Ink.text, 26.dp); Text(t, fontSize = Size.body, modifier = Modifier.padding(start = 14.dp)) } }
    }
}
