package com.ung6.ddaymuseum

import androidx.compose.runtime.setValue
import androidx.navigation.NavBackStackEntry
import com.ung6.ddaymuseum.ui.screens.PlayScreen
import com.ung6.ddaymuseum.ui.screens.GuideScreen
import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.ung6.ddaymuseum.data.CalEvent
import com.ung6.ddaymuseum.data.DDay
import com.ung6.ddaymuseum.data.FontKeys
import com.ung6.ddaymuseum.logic.Net
import com.ung6.ddaymuseum.ui.AppTheme
import com.ung6.ddaymuseum.ui.Fonts
import com.ung6.ddaymuseum.ui.Ink
import com.ung6.ddaymuseum.ui.screens.CalImageScreen
import com.ung6.ddaymuseum.ui.screens.CalendarScreen
import com.ung6.ddaymuseum.ui.screens.ChannelAddScreen
import com.ung6.ddaymuseum.ui.screens.DDayDetailScreen
import com.ung6.ddaymuseum.ui.screens.DDayEditScreen
import com.ung6.ddaymuseum.ui.screens.DDayListScreen
import com.ung6.ddaymuseum.ui.screens.DecorateScreen
import com.ung6.ddaymuseum.ui.screens.EventEditScreen
import com.ung6.ddaymuseum.ui.screens.GalleryScreen
import com.ung6.ddaymuseum.ui.screens.HomeScreen
import com.ung6.ddaymuseum.ui.screens.MuseumAddScreen
import com.ung6.ddaymuseum.ui.screens.MuseumScreen
import com.ung6.ddaymuseum.ui.screens.MuseumViewScreen
import com.ung6.ddaymuseum.ui.screens.NewsScreen
import com.ung6.ddaymuseum.ui.screens.SettingsScreen
import com.ung6.ddaymuseum.ui.screens.YearScreen
import com.ung6.ddaymuseum.ui.screens.museumOrder
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

class MainActivity : ComponentActivity() {
    companion object {
        const val EXTRA_DDAY = "dday"
        const val EXTRA_ROUTE = "route"
    }

    private val vm: AppViewModel by viewModels()

    /** 앱을 다시 열 때마다 올라간다 → 홈의 등장 모션이 한 번 다시 나온다. */
    private val openCount = mutableIntStateOf(0)

    /** 위젯·알림·바로가기·공유로 열 때 갈 화면. */
    private val pendingRoute = mutableStateOf<String?>(null)

    private val askNotify = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        if (savedInstanceState == null) pendingRoute.value = routeFrom(intent)
        setContent {
            val data by vm.data.collectAsStateWithLifecycle()
            // C 스타일이면 밝은 종이 색으로
            SideEffect { Ink.dark = data.settings.uiStyle != "C" }
            AppTheme(Fonts.family(data.settings.appFont, data.customFonts)) {
                Box(Modifier.fillMaxSize().background(Ink.bg)) {
                    AppNav(vm, openCount.intValue, pendingRoute.value, { pendingRoute.value = null }, ::requestNotify)
                }
            }
            // 알림을 켜 둔 D-day·일정이 있으면 알림 허락을 한 번 묻는다.
            LaunchedEffect(data.ddays.any { it.alert.on } || data.events.any { it.remindMin != null }) {
                if (data.ddays.any { it.alert.on } || data.events.any { it.remindMin != null }) requestNotify()
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        routeFrom(intent)?.let { pendingRoute.value = it }
    }

    override fun onStart() {
        super.onStart()
        openCount.intValue++
    }

    private fun requestNotify() {
        if (Build.VERSION.SDK_INT >= 33 && !com.ung6.ddaymuseum.system.Alarms.canNotify(this)) askNotify.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    private fun routeFrom(i: Intent?): String? {
        i ?: return null
        if (i.action == Intent.ACTION_SEND) {
            val text = i.getStringExtra(Intent.EXTRA_TEXT) ?: return null
            val url = Regex("https?://\\S+").find(text)?.value ?: return null
            val tab = if (Net.kindOfLink(url) == com.ung6.ddaymuseum.data.MuseumKind.YOUTUBE) 0 else 2
            return "madd?url=${Uri.encode(url)}&tab=$tab"
        }
        i.getStringExtra(EXTRA_DDAY)?.let { return "detail/$it" }
        return i.getStringExtra(EXTRA_ROUTE)
    }
}

@Composable
private fun AppNav(vm: AppViewModel, openCount: Int, pending: String?, consumed: () -> Unit, askNotify: () -> Unit) {
    val nav = rememberNavController()
    val data by vm.data.collectAsStateWithLifecycle()
    val layout = vm.layout
    val scope = rememberCoroutineScope()
    val ctx = androidx.compose.ui.platform.LocalContext.current
    fun home() = nav.popBackStack("home", inclusive = false)
    // 백업 파일을 골라 되돌리기(다시 설치한 사람이 처음 화면에서 바로 쓴다).
    var askRestore by remember { mutableStateOf<Uri?>(null) }
    fun doRestore(uri: Uri) {
        android.widget.Toast.makeText(ctx, "백업을 불러오는 중이에요…", android.widget.Toast.LENGTH_SHORT).show()
        scope.launch {
            val ok = runCatching { vm.restore(uri) }.isSuccess
            android.widget.Toast.makeText(ctx, if (ok) "백업을 불러왔어요." else "이 파일로는 되돌리지 못했어요. dday로 시작하는 zip 파일을 골라 주세요.", android.widget.Toast.LENGTH_LONG).show()
            if (ok) home()
        }
    }
    val pickBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) { if (com.ung6.ddaymuseum.system.AutoBackup.worthSaving(data)) askRestore = uri else doRestore(uri) }
    }
    askRestore?.let { uri ->
        com.ung6.ddaymuseum.ui.ConfirmDialog("백업으로 바꿀까요?", "지금 앱에 있는 D-day·달력·박물관이 백업 내용으로 바뀌어요. 바꾼 뒤에도 설정에서 '되돌리기 취소'를 할 수 있어요.", "바꾸기", { askRestore = null }) { doRestore(uri) }
    }
    val openBackup = { pickBackup.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) }
    val galleryFiles = remember(data) { vm.repo.mediaFiles().map { it.absolutePath } }

    // 처음 켰을 때 한 번만 사용법을 보여 준다.
    LaunchedEffect(Unit) { if (!data.settings.guideSeen && pending == null) nav.navigate("guide") }

    LaunchedEffect(pending) {
        if (pending != null) {
            runCatching { nav.navigate(pending) }
            consumed()
        }
    }

    // 폰 사진첩에서 그림 하나 고르기(달력 그림용). 고르면 앱 안으로 복사한 경로를 넘긴다.
    val pickCallback = remember { mutableStateOf<((String) -> Unit)?>(null) }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch {
            runCatching { vm.importMedia(uri) }
                .onSuccess { m -> pickCallback.value?.invoke(m.path) }
                .onFailure { android.widget.Toast.makeText(ctx, "그 파일을 읽지 못했어요. 다른 그림을 골라 보세요.", android.widget.Toast.LENGTH_LONG).show() }
        }
    }
    val pickFromPhone: ((String) -> Unit) -> Unit = { cb ->
        pickCallback.value = cb
        pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }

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
                onRestore = openBackup,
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
            if (d == null) { BackOnce(nav, entry); return@composable }
            DDayDetailScreen(
                d = d,
                data = data,
                layout = layout,
                onBack = { if (!nav.popBackStack()) nav.navigate("home") },
                onEdit = { nav.navigate("edit/${d.id}") },
                onDecorate = { nav.navigate("deco/${d.id}") },
                onRepresentative = { vm.setRepresentative(d.id) },
                onHidden = { vm.setHidden(d.id, it) },
                onDelete = { vm.delete(d.id); nav.popBackStack() },
                onNotify = { vm.setSettings { it.copy(notify = true) }; com.ung6.ddaymuseum.system.Phone.openNotifySettings(ctx) },
                onWallpaper = { vm.setSettings { it.copy(wallpaperDDay = if (d.id == data.representativeId) "" else d.id) }; com.ung6.ddaymuseum.system.Phone.openWallpaper(ctx) },
            )
        }
        composable("edit/{id}") { entry ->
            val id = entry.arguments?.getString("id")
            val existing = if (id == "new") null else vm.dday(id)
            val initial = remember(id) {
                existing ?: DDay(id = vm.newId(), name = "", date = LocalDate.now().toString())
            }
            DDayEditScreen(
                initial = initial,
                isNew = existing == null,
                onCancel = { nav.popBackStack() },
                onSave = { d ->
                    vm.save(d)
                    if (d.alert.on) askNotify()
                    nav.popBackStack()
                    if (existing == null) nav.navigate("detail/${d.id}")
                },
            )
        }
        composable("deco/{id}") { entry ->
            val d = vm.dday(entry.arguments?.getString("id"))
            if (d == null) { BackOnce(nav, entry); return@composable }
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
                onGallery = { nav.navigate("gal") },
                onBackup = vm::backup,
                onRestore = vm::restore,
                askNotify = askNotify,
                canUndoRestore = vm.repo.canUndoRestore(),
                onUndoRestore = vm::undoRestore,
                onGuide = { nav.navigate("guide") },
            )
        }

        // ---------- 달력 ----------
        composable("cal") { CalRoute(nav, vm, data, layout, null) }
        composable("cal/{ym}") { e -> CalRoute(nav, vm, data, layout, e.arguments?.getString("ym")?.let { runCatching { YearMonth.parse(it) }.getOrNull() }) }
        composable("year/{y}") { e ->
            YearScreen(
                data = data,
                year = e.arguments?.getString("y")?.toIntOrNull() ?: LocalDate.now().year,
                onBack = { nav.popBackStack() },
                onMonth = { ym -> nav.navigate("cal/$ym") { popUpTo("home") } },
                onMonthImage = { ym -> nav.navigate("calimg/$ym") },
                onYearImage = { y -> nav.navigate("calyear/$y") },
                onCalendar = vm::setCalendar,
            )
        }
        composable("calimg/{ym}") { e ->
            val ym = YearMonth.parse(e.arguments?.getString("ym"))
            CalImageScreen(
                title = "${ym.year}년 ${ym.monthValue}월 그림",
                ym = ym, year = false,
                current = data.calendar.months[ym.toString()],
                pickFromPhone = pickFromPhone,
                galleryFiles = galleryFiles,
                onBack = { nav.popBackStack() },
                onSave = { vm.setMonthImage(ym.toString(), it); nav.popBackStack() },
            )
        }
        composable("calyear/{y}") { e ->
            val y = e.arguments?.getString("y")?.toIntOrNull() ?: LocalDate.now().year
            CalImageScreen(
                title = "${y}년 한 장 달력",
                ym = YearMonth.of(y, 1), year = true,
                current = data.calendar.years[y.toString()],
                pickFromPhone = pickFromPhone,
                galleryFiles = galleryFiles,
                onBack = { nav.popBackStack() },
                onSave = { vm.setYearImage(y.toString(), it); nav.popBackStack() },
            )
        }
        composable(
            "event/{id}?date={date}",
            arguments = listOf(navArgument("date") { type = NavType.StringType; nullable = true; defaultValue = null }),
        ) { e ->
            val id = e.arguments?.getString("id")
            val existing = data.events.find { it.id == id }
            val initial = remember(id) {
                existing ?: CalEvent(id = UUID.randomUUID().toString().take(12), name = "", date = e.arguments?.getString("date") ?: LocalDate.now().toString())
            }
            EventEditScreen(
                initial = initial,
                isNew = existing == null,
                data = data,
                onBack = { nav.popBackStack() },
                onSave = { ev, asD, show, mode -> vm.saveEvent(ev, asD, show, mode); if (ev.remindMin != null) askNotify(); nav.popBackStack() },
                onDelete = { vm.deleteEvent(initial.id); nav.popBackStack() },
            )
        }

        // ---------- 박물관 ----------
        composable("mus") {
            MuseumScreen(
                data = data,
                layout = layout,
                onHome = { home() },
                onAdd = { nav.navigate("madd") },
                onNews = { nav.navigate("news") },
                onOpen = { id, f, c, q -> nav.navigate("mview/$id?f=$f&c=${Uri.encode(c ?: "")}&q=${Uri.encode(q)}") },
                onMove = vm::moveItem,
                onSort = { s -> vm.setSettings { it.copy(museumSort = s) } },
            )
        }
        composable(
            "mview/{id}?f={f}&c={c}&q={q}",
            arguments = listOf(
                navArgument("f") { type = NavType.StringType; defaultValue = "ALL" },
                navArgument("c") { type = NavType.StringType; defaultValue = "" },
                navArgument("q") { type = NavType.StringType; defaultValue = "" },
            ),
        ) { e ->
            val f = e.arguments?.getString("f") ?: "ALL"
            val c = e.arguments?.getString("c")?.takeIf { it.isNotEmpty() }
            MuseumViewScreen(
                data = data,
                order = museumOrder(data, f, c, e.arguments?.getString("q") ?: ""),
                startId = e.arguments?.getString("id") ?: "",
                onBack = { nav.popFrom(e) },
                onSave = vm::saveItem,
                onRemove = vm::deleteItem,
                onEditRange = { nav.navigate("madd?edit=$it") },
            )
        }
        composable(
            "madd?url={url}&tab={tab}&edit={edit}",
            arguments = listOf(
                navArgument("url") { type = NavType.StringType; defaultValue = "" },
                navArgument("tab") { type = NavType.IntType; defaultValue = 0 },
                navArgument("edit") { type = NavType.StringType; defaultValue = "" },
            ),
        ) { e ->
            val editing = remember { data.museum.find { it.id == e.arguments?.getString("edit") } }
            MuseumAddScreen(
                data = data,
                initialUrl = e.arguments?.getString("url") ?: "",
                initialTab = e.arguments?.getInt("tab") ?: 0,
                importMedia = vm::importMedia,
                saveThumb = { url -> runCatching { vm.repo.saveBytes(Net.getBytes(url), "jpg") }.getOrNull() },
                galleryFiles = galleryFiles,
                onBack = { nav.popBackStack() },
                existing = editing,
                onSave = { items ->
                    if (editing != null) { vm.saveItem(items.first()); nav.popBackStack(); return@MuseumAddScreen }
                    vm.saveItems(items)
                    nav.popBackStack()
                    if (nav.currentDestination?.route != "mus") nav.navigate("mus")
                },
                onAddCategory = vm::addCategory,
            )
        }
        composable("news") {
            NewsScreen(
                data = data,
                onBack = { if (!nav.popBackStack()) nav.navigate("home") },
                onMakeClip = { url -> nav.navigate("madd?url=${Uri.encode(url)}&tab=0") },
                onAddChannel = { nav.navigate("chan/new") },
                onEditChannel = { nav.navigate("chan/$it") },
                onRefresh = { done -> vm.refreshNews(done) },
                onSeen = vm::markSeen,
                onPlay = { nav.navigate("play/${it.videoId}") },
            )
        }
        composable("play/{id}") { e ->
            val n = remember { data.news.find { it.videoId == e.arguments?.getString("id") } }
            if (n == null) { BackOnce(nav, e); return@composable }
            PlayScreen(n, onBack = { nav.popBackStack() }) { nav.navigate("madd?url=${Uri.encode("https://www.youtube.com/" + if (n.shorts) "shorts/${n.videoId}" else "watch?v=${n.videoId}")}&tab=0") }
        }
        composable("guide") {
            GuideScreen(
                hasDDay = data.ddays.isNotEmpty(),
                onClose = { vm.setSettings { it.copy(guideSeen = true) }; if (!nav.popBackStack()) nav.navigate("home") },
                onAdd = { vm.setSettings { it.copy(guideSeen = true) }; nav.popBackStack(); nav.navigate("edit/new") },
                onRestore = openBackup,
            )
        }
        composable("chan/{id}") { e ->
            val existing = data.channels.find { it.id == e.arguments?.getString("id") }
            ChannelAddScreen(
                data = data,
                existing = existing,
                onBack = { nav.popBackStack() },
                onSave = { vm.saveChannel(it); nav.popBackStack() },
                onDelete = { existing?.let { vm.deleteChannel(it.id) }; nav.popBackStack() },
                onAddCategory = vm::addCategory,
            )
        }

        // ---------- 갤러리 ----------
        composable("gal") {
            val files = remember(data) { vm.repo.mediaFiles() }
            GalleryScreen(
                data = data,
                files = files,
                usage = { vm.repo.usage(it, data) },
                onHome = { nav.popBackStack() },
                onDelete = vm::deleteFiles,
            )
        }
    }
}

@Composable
private fun CalRoute(nav: NavHostController, vm: AppViewModel, data: com.ung6.ddaymuseum.data.AppData, layout: com.ung6.ddaymuseum.ui.LayoutSpec, start: YearMonth?) {
    CalendarScreen(
        data = data,
        layout = layout,
        startMonth = start,
        onHome = { nav.popBackStack("home", inclusive = false) },
        onYear = { y -> nav.navigate("year/$y") },
        onAddEvent = { d -> nav.navigate("event/new?date=$d") },
        onOpenEvent = { id -> nav.navigate("event/$id") },
        onOpenDDay = { id -> nav.navigate("detail/$id") },
        onMonthImage = { ym -> nav.navigate("calimg/$ym") },
    )
}

/** 지워진 D-day 화면에 남아 있으면 한 번 뒤로 간다. */
@Composable
private fun BackOnce(nav: NavHostController, entry: NavBackStackEntry) {
    // 이미 나가는 중인 화면이면 또 뒤로 가지 않는다(홈까지 닫히는 것을 막는다).
    LaunchedEffect(Unit) { nav.popFrom(entry) }
}

/** 이 화면이 맨 앞일 때만 뒤로 간다. */
private fun NavHostController.popFrom(entry: NavBackStackEntry) {
    if (currentBackStackEntry?.id == entry.id) popBackStack()
}
