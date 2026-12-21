package com.ung6.ddaymuseum

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.ung6.ddaymuseum.data.DDay
import com.ung6.ddaymuseum.data.FontKeys
import com.ung6.ddaymuseum.ui.AppTheme
import com.ung6.ddaymuseum.ui.Fonts
import com.ung6.ddaymuseum.ui.Ink
import com.ung6.ddaymuseum.ui.screens.ComingSoonScreen
import com.ung6.ddaymuseum.ui.screens.DDayDetailScreen
import com.ung6.ddaymuseum.ui.screens.DDayEditScreen
import com.ung6.ddaymuseum.ui.screens.DDayListScreen
import com.ung6.ddaymuseum.ui.screens.DecorateScreen
import com.ung6.ddaymuseum.ui.screens.HomeScreen
import com.ung6.ddaymuseum.ui.screens.SettingsScreen
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    /** 앱을 다시 열 때마다 올라간다 → 홈의 등장 모션이 한 번 다시 나온다. */
    private val openCount = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val data by vm.data.collectAsStateWithLifecycle()
            AppTheme(Fonts.family(data.settings.appFont, data.customFonts)) {
                Box(Modifier.fillMaxSize().background(Ink.bg)) {
                    AppNav(vm, openCount.intValue)
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        openCount.intValue++
    }
}

@Composable
private fun AppNav(vm: AppViewModel, openCount: Int) {
    val nav = rememberNavController()
    val data by vm.data.collectAsStateWithLifecycle()
    val layout = vm.layout
    fun home() = nav.popBackStack("home", inclusive = false)

    NavHost(nav, startDestination = "home") {
        composable("home") {
            // 홈으로 돌아올 때마다 새 값 → 등장 모션 한 번
            val enterKey = remember { System.nanoTime() }
            HomeScreen(
                data = data,
                layout = layout,
                playKey = enterKey to openCount,
                onOpen = { nav.navigate(it) },
                onOpenDDay = { nav.navigate("detail/$it") },
                onAdd = { nav.navigate("edit/new") },
            )
        }
        composable("list") {
            DDayListScreen(
                data = data,
                layout = layout,
                onHome = { home() },
                onAdd = { nav.navigate("edit/new") },
                onOpen = { nav.navigate("detail/$it") },
                onSort = { m -> vm.setSettings { it.copy(sort = m) } },
                onMove = vm::move,
            )
        }
        composable("detail/{id}") { entry ->
            val d = vm.dday(entry.arguments?.getString("id")) ?: data.ddays.find { it.id == entry.arguments?.getString("id") }
            if (d == null) { BackOnce(nav); return@composable }
            DDayDetailScreen(
                d = d,
                data = data,
                layout = layout,
                onBack = { nav.popBackStack() },
                onEdit = { nav.navigate("edit/${d.id}") },
                onDecorate = { nav.navigate("deco/${d.id}") },
                onRepresentative = { vm.setRepresentative(d.id) },
                onHidden = { vm.setHidden(d.id, it) },
                onDelete = { vm.delete(d.id); nav.popBackStack() },
            )
        }
        composable("edit/{id}") { entry ->
            val id = entry.arguments?.getString("id")
            val existing = if (id == "new") null else vm.dday(id)
            val initial = remember(id) {
                existing ?: DDay(id = vm.newId(), name = "", date = LocalDate.now().plusDays(100).toString())
            }
            DDayEditScreen(
                initial = initial,
                isNew = existing == null,
                onCancel = { nav.popBackStack() },
                onSave = { d ->
                    vm.save(d)
                    nav.popBackStack()
                    if (existing == null) nav.navigate("detail/${d.id}")
                },
            )
        }
        composable("deco/{id}") { entry ->
            val d = vm.dday(entry.arguments?.getString("id"))
            if (d == null) { BackOnce(nav); return@composable }
            DecorateScreen(
                d = d,
                data = data,
                layout = layout,
                importMedia = vm::importMedia,
                addFont = { FontKeys.custom(vm.addFont(it).id) },
                onCancel = { nav.popBackStack() },
                onSave = { vm.setDecor(d.id, it); nav.popBackStack() },
            )
        }
        composable("settings") {
            SettingsScreen(
                data = data,
                layout = layout,
                onHome = { home() },
                onSettings = vm::setSettings,
                addFont = { FontKeys.custom(vm.addFont(it).id) },
                removeFont = vm::removeFont,
            )
        }
        composable("cal") { ComingSoonScreen("달력", "5단계", "월 달력, 일정·메모, 일정마다 'D-day로 보기', 받은 달력 이미지 맞추기.") { home() } }
        composable("mus") { ComingSoonScreen("클립 박물관", "7단계", "유튜브 구간 클립, 사진·영상·GIF 전시, 새 소식, 크게 보기.") { home() } }
        composable("gal") { ComingSoonScreen("갤러리", "7단계", "앱에 올린 파일 보관함, 용량, 쓰이는 곳, 안 쓰는 파일 지우기.") { home() } }
    }
}

/** 지워진 D-day 화면에 남아 있으면 한 번 뒤로 간다. */
@Composable
private fun BackOnce(nav: NavHostController) {
    androidx.compose.runtime.LaunchedEffect(Unit) { nav.popBackStack() }
}
