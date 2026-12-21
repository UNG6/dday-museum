package com.ung6.ddaymuseum

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import com.ung6.ddaymuseum.data.AppData
import com.ung6.ddaymuseum.data.CustomFont
import com.ung6.ddaymuseum.data.DDay
import com.ung6.ddaymuseum.data.Decor
import com.ung6.ddaymuseum.data.FontKeys
import com.ung6.ddaymuseum.data.ImportedMedia
import com.ung6.ddaymuseum.data.Repo
import com.ung6.ddaymuseum.data.Settings
import com.ung6.ddaymuseum.ui.LayoutSpec
import kotlinx.coroutines.flow.StateFlow
import java.util.UUID

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = Repo(app)
    val data: StateFlow<AppData> = repo.data
    val layout: LayoutSpec = LayoutSpec.load(app)

    fun dday(id: String?): DDay? = data.value.ddays.find { it.id == id }

    fun newId(): String = UUID.randomUUID().toString().take(12)

    /** 추가 또는 고치기. 첫 D-day는 자동으로 대표가 된다. */
    fun save(d: DDay) = repo.update { a ->
        val exists = a.ddays.any { it.id == d.id }
        val list = if (exists) a.ddays.map { if (it.id == d.id) d else it }
        else a.ddays + d.copy(createdAt = System.currentTimeMillis())
        a.copy(ddays = list, representativeId = a.representativeId ?: d.id)
    }

    fun delete(id: String) = repo.update { a ->
        val list = a.ddays.filterNot { it.id == id }
        a.copy(
            ddays = list,
            representativeId = if (a.representativeId == id) list.firstOrNull { !it.hidden }?.id else a.representativeId,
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

    fun setSettings(change: (Settings) -> Settings) = repo.update { it.copy(settings = change(it.settings)) }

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
}
