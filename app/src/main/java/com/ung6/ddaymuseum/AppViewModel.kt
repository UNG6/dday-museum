package com.ung6.ddaymuseum

import com.ung6.ddaymuseum.system.AutoBackup
import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ung6.ddaymuseum.data.AppData
import com.ung6.ddaymuseum.data.CalEvent
import com.ung6.ddaymuseum.data.CalImage
import com.ung6.ddaymuseum.data.Channel
import com.ung6.ddaymuseum.data.CustomFont
import com.ung6.ddaymuseum.data.DDay
import com.ung6.ddaymuseum.data.Decor
import com.ung6.ddaymuseum.data.FontKeys
import com.ung6.ddaymuseum.data.ImportedMedia
import com.ung6.ddaymuseum.data.MuseumItem
import com.ung6.ddaymuseum.data.Repo
import com.ung6.ddaymuseum.data.Settings
import com.ung6.ddaymuseum.system.Alarms
import com.ung6.ddaymuseum.system.DDayWidget
import com.ung6.ddaymuseum.system.News
import com.ung6.ddaymuseum.system.NewsWorker
import com.ung6.ddaymuseum.ui.LayoutSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.util.UUID

class AppViewModel(private val app: Application) : AndroidViewModel(app) {
    val repo = Repo.get(app)
    val data: StateFlow<AppData> = repo.data
    val layout: LayoutSpec = LayoutSpec.load(app)

    private var sync: Job? = null
    private val listener: (AppData) -> Unit = { d ->
        // 바뀐 뒤 잠깐 기다렸다가 위젯·알림을 한 번에 맞춘다.
        sync?.cancel()
        sync = viewModelScope.launch(Dispatchers.Default) {
            delay(400)
            runCatching { DDayWidget.updateAll(app, d) }
            runCatching { Alarms.schedule(app, d) }
        }
    }

    init {
        repo.listeners += listener
        Alarms.channels(app)
        Alarms.schedule(app)
        NewsWorker.plan(app)
        AutoBackup.plan(app)
    }

    override fun onCleared() {
        repo.listeners -= listener
    }

    fun dday(id: String?): DDay? = data.value.ddays.find { it.id == id }

    fun newId(): String = UUID.randomUUID().toString().take(12)

    /** 추가 또는 고치기. 첫 D-day는 자동으로 홈 큰 칸에 뜬다. */
    fun save(d: DDay) = repo.update { a ->
        val exists = a.ddays.any { it.id == d.id }
        val list = if (exists) a.ddays.map { if (it.id == d.id) d else it }
        else a.ddays + d.copy(createdAt = System.currentTimeMillis())
        // 달력 일정에서 만든 D-day면 일정도 같이 고친다.
        val events = if (d.eventId == null) a.events else a.events.map { if (it.id == d.eventId) it.copy(name = d.name, date = d.date, repeat = d.repeat) else it }
        a.copy(ddays = list, events = events, representativeId = a.representativeId ?: d.id)
    }

    fun delete(id: String) = repo.update { a ->
        val list = a.ddays.filterNot { it.id == id }
        a.copy(
            ddays = list,
            representativeId = if (a.representativeId == id) list.firstOrNull { !it.hidden }?.id else a.representativeId,
            events = a.events.map { if (it.ddayId == id) it.copy(ddayId = null) else it },
        )
    }

    fun setRepresentative(id: String) = repo.update { it.copy(representativeId = id) }

    fun setHidden(id: String, hidden: Boolean) = repo.update { a ->
        a.copy(ddays = a.ddays.map { if (it.id == id) it.copy(hidden = hidden) else it })
    }

    /** 내 순서 바꾸기(목록의 손잡이로 끌기). */
    fun move(fromId: String, toId: String) = repo.update { a ->
        val list = a.ddays.toMutableList()
        val from = list.indexOfFirst { it.id == fromId }
        val to = list.indexOfFirst { it.id == toId }
        if (from < 0 || to < 0 || from == to) return@update a
        list.add(to, list.removeAt(from))
        a.copy(ddays = list)
    }

    fun setDecor(id: String, decor: Decor) = repo.update { a ->
        a.copy(ddays = a.ddays.map { if (it.id == id) it.copy(decor = decor) else it })
    }

    fun setSettings(change: (Settings) -> Settings) {
        repo.update { it.copy(settings = change(it.settings)) }
        NewsWorker.plan(app)
        AutoBackup.plan(app)
    }

    suspend fun importMedia(uri: Uri): ImportedMedia = repo.importMedia(uri)

    suspend fun addFont(uri: Uri): CustomFont {
        val f = repo.importFont(uri)
        repo.update { it.copy(customFonts = it.customFonts + f) }
        return f
    }

    fun removeFont(id: String) = repo.update { a ->
        val key = FontKeys.custom(id)
        a.copy(
            customFonts = a.customFonts.filterNot { it.id == id },
            settings = if (a.settings.appFont == key) a.settings.copy(appFont = FontKeys.SYSTEM) else a.settings,
            ddays = a.ddays.map { d ->
                if (d.decor.text.font == key) d.copy(decor = d.decor.copy(text = d.decor.text.copy(font = ""))) else d
            },
        )
    }

    // ---------- 달력 ----------

    /**
     * 일정 저장. 'D-day로 보기'를 켜면 같은 이름·날짜의 D-day를 만들어 이어 두고,
     * 끄면 이어 둔 D-day를 지운다. 'D-day 탭에 보이기'는 그 D-day의 숨김을 뜻한다.
     */
    fun saveEvent(e: CalEvent, asDDay: Boolean, showInTab: Boolean, countMode: com.ung6.ddaymuseum.data.CountMode) = repo.update { a ->
        var ddays = a.ddays
        var ev = e
        val linked = ddays.find { it.id == e.ddayId }
        if (asDDay) {
            val d = (linked ?: DDay(id = newId(), name = e.name, date = e.date, createdAt = System.currentTimeMillis()))
                .copy(name = e.name, date = e.date, repeat = e.repeat, hidden = !showInTab, countMode = countMode, eventId = e.id)
            ddays = if (linked != null) ddays.map { if (it.id == d.id) d else it } else ddays + d
            ev = e.copy(ddayId = d.id)
        } else if (linked != null) {
            ddays = ddays.filterNot { it.id == linked.id }
            ev = e.copy(ddayId = null)
        }
        val events = if (a.events.any { it.id == e.id }) a.events.map { if (it.id == e.id) ev else it } else a.events + ev
        a.copy(events = events, ddays = ddays, representativeId = a.representativeId ?: ddays.firstOrNull()?.id)
    }

    fun deleteEvent(id: String) = repo.update { a ->
        val e = a.events.find { it.id == id }
        val ddays = a.ddays.filterNot { e?.ddayId != null && it.id == e.ddayId }
        a.copy(events = a.events.filterNot { it.id == id }, ddays = ddays, representativeId = if (ddays.none { it.id == a.representativeId }) ddays.firstOrNull()?.id else a.representativeId)
    }

    fun setMonthImage(ym: String, img: CalImage?) = repo.update { a ->
        a.copy(calendar = a.calendar.copy(months = if (img == null) a.calendar.months - ym else a.calendar.months + (ym to img)))
    }

    fun setYearImage(y: String, img: CalImage?) = repo.update { a ->
        a.copy(calendar = a.calendar.copy(years = if (img == null) a.calendar.years - y else a.calendar.years + (y to img)))
    }

    fun setCalendar(change: (com.ung6.ddaymuseum.data.CalendarDecor) -> com.ung6.ddaymuseum.data.CalendarDecor) =
        repo.update { it.copy(calendar = change(it.calendar)) }

    // ---------- 박물관 ----------

    fun saveItem(item: MuseumItem) = repo.update { a ->
        val exists = a.museum.any { it.id == item.id }
        val cats = if (item.category in a.categories) a.categories else a.categories + item.category
        a.copy(
            museum = if (exists) a.museum.map { if (it.id == item.id) item else it } else listOf(item.copy(createdAt = System.currentTimeMillis())) + a.museum,
            categories = cats,
        )
    }

    fun saveItems(items: List<MuseumItem>) = repo.update { a ->
        val now = System.currentTimeMillis()
        val cats = (a.categories + items.map { it.category }).distinct()
        a.copy(museum = items.mapIndexed { i, it -> it.copy(createdAt = now + i) } + a.museum, categories = cats)
    }

    fun deleteItem(id: String) = repo.update { a -> a.copy(museum = a.museum.filterNot { it.id == id }) }

    fun moveItem(fromId: String, toId: String) = repo.update { a ->
        val list = a.museum.toMutableList()
        val from = list.indexOfFirst { it.id == fromId }
        val to = list.indexOfFirst { it.id == toId }
        if (from < 0 || to < 0 || from == to) return@update a
        list.add(to, list.removeAt(from))
        a.copy(museum = list)
    }

    fun addCategory(name: String) = repo.update { a -> if (name.isBlank() || name in a.categories) a else a.copy(categories = a.categories + name.trim()) }

    // ---------- 새 소식 ----------

    fun saveChannel(c: Channel) {
        repo.update { a ->
            val cats = if (c.category in a.categories) a.categories else a.categories + c.category
            a.copy(channels = if (a.channels.any { it.id == c.id }) a.channels.map { if (it.id == c.id) c else it } else a.channels + c, categories = cats)
        }
        NewsWorker.plan(app)
        refreshNews()
    }

    fun deleteChannel(id: String) {
        repo.update { a ->
            val ch = a.channels.find { it.id == id }
            a.copy(channels = a.channels.filterNot { it.id == id }, news = a.news.filterNot { ch != null && it.channelId == ch.channelId })
        }
        NewsWorker.plan(app)
    }

    fun refreshNews(done: (Int) -> Unit = {}) = viewModelScope.launch {
        val n = runCatching { News.refresh(app, notify = false) }.getOrDefault(-1)
        done(n)
    }

    fun markSeen(videoIds: Collection<String>) = repo.update { a ->
        a.copy(news = a.news.map { if (it.videoId in videoIds) it.copy(seen = true) else it })
    }

    // ---------- 갤러리·백업 ----------

    fun deleteFiles(paths: Collection<String>) {
        repo.deleteFiles(paths)
        // 지운 파일을 쓰던 곳은 비운다.
        repo.update { a ->
            a.copy(
                ddays = a.ddays.map { d -> if (d.decor.bg.file in paths) d.copy(decor = d.decor.copy(bg = d.decor.bg.copy(type = com.ung6.ddaymuseum.data.BgType.NONE, file = null))) else d },
                museum = a.museum.filterNot { it.file != null && it.file in paths }.map { if (it.thumb in paths) it.copy(thumb = null) else it },
                calendar = a.calendar.copy(
                    bg = if (a.calendar.bg.file in paths) com.ung6.ddaymuseum.data.Background() else a.calendar.bg,
                    months = a.calendar.months.filterValues { it.file !in paths },
                    years = a.calendar.years.filterValues { it.file !in paths },
                ),
            )
        }
    }

    suspend fun backup(uri: Uri) = repo.backup(uri)
    suspend fun restore(uri: Uri) = repo.restore(uri)
    fun undoRestore() = repo.undoRestore()
}
