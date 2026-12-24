package com.ung6.ddaymuseum.logic

import com.ung6.ddaymuseum.data.ChannelKind
import com.ung6.ddaymuseum.data.MuseumKind
import com.ung6.ddaymuseum.data.NewsItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.OffsetDateTime

/** 링크 읽기: 유튜브 영상 id, 제목, 채널 새 영상(RSS), 게시물 미리보기. */
object Net {
    private const val UA = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Mobile Safari/537.36"

    /** 유튜브 링크에서 영상 id. 쇼츠면 shorts = true. */
    fun youtubeId(url: String): Pair<String, Boolean>? {
        val u = url.trim()
        val patterns = listOf(
            Regex("youtu\\.be/([A-Za-z0-9_-]{11})") to false,
            Regex("[?&]v=([A-Za-z0-9_-]{11})") to false,
            Regex("/shorts/([A-Za-z0-9_-]{11})") to true,
            Regex("/embed/([A-Za-z0-9_-]{11})") to false,
            Regex("/live/([A-Za-z0-9_-]{11})") to false,
        )
        for ((re, shorts) in patterns) re.find(u)?.let { return it.groupValues[1] to shorts }
        return null
    }

    /** 링크에 붙은 시작 시각(?t=90, &t=1m30s). */
    fun youtubeStart(url: String): Float {
        val t = Regex("[?&](?:t|start)=([0-9hms]+)").find(url)?.groupValues?.get(1) ?: return 0f
        if (t.all { it.isDigit() }) return t.toFloat()
        var sec = 0
        Regex("(\\d+)([hms])").findAll(t).forEach { m ->
            val n = m.groupValues[1].toInt()
            sec += when (m.groupValues[2]) { "h" -> n * 3600; "m" -> n * 60; else -> n }
        }
        return sec.toFloat()
    }

    fun thumbUrl(videoId: String) = "https://i.ytimg.com/vi/$videoId/hqdefault.jpg"

    fun kindOfLink(url: String): MuseumKind = when {
        youtubeId(url) != null -> MuseumKind.YOUTUBE
        Regex("(^|//|\\.)(x|twitter)\\.com/").containsMatchIn(url) -> MuseumKind.X
        "instagram.com" in url -> MuseumKind.INSTAGRAM
        else -> MuseumKind.LINK
    }

    fun channelKind(url: String): ChannelKind = when {
        Regex("(^|//|\\.)(x|twitter)\\.com/").containsMatchIn(url) -> ChannelKind.X
        "instagram.com" in url -> ChannelKind.INSTAGRAM
        else -> ChannelKind.YOUTUBE
    }

    suspend fun get(url: String): String = withContext(Dispatchers.IO) {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 10_000
        c.readTimeout = 15_000
        c.setRequestProperty("User-Agent", UA)
        c.setRequestProperty("Accept-Language", "ko,en;q=0.8")
        try {
            if (c.responseCode !in 200..299) error("HTTP ${c.responseCode}")
            c.inputStream.bufferedReader().use { it.readText() }
        } finally {
            c.disconnect()
        }
    }

    suspend fun getBytes(url: String): ByteArray = withContext(Dispatchers.IO) {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 10_000
        c.readTimeout = 15_000
        c.setRequestProperty("User-Agent", UA)
        try {
            if (c.responseCode !in 200..299) error("HTTP ${c.responseCode}")
            c.inputStream.use { it.readBytes() }
        } finally {
            c.disconnect()
        }
    }

    /** 유튜브 영상 제목·채널 이름(oEmbed). */
    suspend fun youtubeTitle(url: String): Pair<String, String>? = runCatching {
        val body = get("https://www.youtube.com/oembed?format=json&url=" + URLEncoder.encode(url, "UTF-8"))
        val title = jsonString(body, "title") ?: return@runCatching null
        title to (jsonString(body, "author_name") ?: "")
    }.getOrNull()

    private fun jsonString(body: String, key: String): String? =
        Regex("\"$key\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"").find(body)?.groupValues?.get(1)?.let(::unescapeJson)

    private fun unescapeJson(s: String): String {
        val sb = StringBuilder()
        var i = 0
        while (i < s.length) {
            val ch = s[i]
            if (ch == '\\' && i + 1 < s.length) {
                when (val n = s[i + 1]) {
                    'n' -> sb.append('\n'); 't' -> sb.append('\t'); '/' -> sb.append('/')
                    '"' -> sb.append('"'); '\\' -> sb.append('\\')
                    'u' -> if (i + 5 < s.length) { sb.append(s.substring(i + 2, i + 6).toInt(16).toChar()); i += 4 }
                    else -> sb.append(n)
                }
                i += 2
            } else { sb.append(ch); i++ }
        }
        return sb.toString()
    }

    /** 채널 링크(@아이디, /channel/UC…, 영상 링크)에서 채널 id와 이름을 찾는다. */
    suspend fun resolveYoutubeChannel(input: String): Pair<String, String>? = runCatching {
        val t = input.trim()
        Regex("(UC[A-Za-z0-9_-]{22})").find(t)?.let { m ->
            val id = m.groupValues[1]
            return@runCatching id to (feedTitle(id) ?: "유튜브 채널")
        }
        val url = when {
            t.startsWith("@") -> "https://www.youtube.com/$t"
            t.startsWith("http") -> t
            else -> "https://www.youtube.com/@$t"
        }
        val html = get(url)
        val id = Regex("\"(?:channelId|externalId|browseId)\"\\s*:\\s*\"(UC[A-Za-z0-9_-]{22})\"").find(html)?.groupValues?.get(1)
            ?: Regex("youtube\\.com/channel/(UC[A-Za-z0-9_-]{22})").find(html)?.groupValues?.get(1)
            ?: return@runCatching null
        id to (feedTitle(id) ?: ogTag(html, "og:title") ?: "유튜브 채널")
    }.getOrNull()

    private suspend fun feedTitle(channelId: String): String? = runCatching {
        val xml = get("https://www.youtube.com/feeds/videos.xml?channel_id=$channelId")
        Regex("<title>([^<]*)</title>").find(xml)?.groupValues?.get(1)?.let(::unescapeXml)
    }.getOrNull()

    /** 채널의 최근 영상(RSS, 보통 15개). */
    suspend fun channelVideos(channelId: String, channelName: String): List<NewsItem> {
        val xml = get("https://www.youtube.com/feeds/videos.xml?channel_id=$channelId")
        return Regex("<entry>(.*?)</entry>", RegexOption.DOT_MATCHES_ALL).findAll(xml).mapNotNull { m ->
            val e = m.groupValues[1]
            val id = Regex("<yt:videoId>([^<]+)</yt:videoId>").find(e)?.groupValues?.get(1) ?: return@mapNotNull null
            val title = Regex("<title>([^<]*)</title>").find(e)?.groupValues?.get(1)?.let(::unescapeXml) ?: ""
            val pub = Regex("<published>([^<]+)</published>").find(e)?.groupValues?.get(1)
                ?.let { runCatching { OffsetDateTime.parse(it).toInstant().toEpochMilli() }.getOrNull() } ?: 0L
            val link = Regex("<link rel=\"alternate\" href=\"([^\"]+)\"").find(e)?.groupValues?.get(1) ?: ""
            NewsItem(videoId = id, channelId = channelId, channelName = channelName, title = title, published = pub, shorts = "/shorts/" in link)
        }.toList()
    }

    /** 게시물 미리보기(og:title, og:image). X·인스타는 막혀 있을 때가 많다. */
    suspend fun preview(url: String): Pair<String?, String?> = runCatching {
        val html = get(url)
        (ogTag(html, "og:title") ?: Regex("<title>([^<]*)</title>").find(html)?.groupValues?.get(1)?.let(::unescapeXml)) to ogTag(html, "og:image")
    }.getOrDefault(null to null)

    private fun ogTag(html: String, prop: String): String? =
        (Regex("<meta[^>]+property=\"$prop\"[^>]+content=\"([^\"]*)\"").find(html)
            ?: Regex("<meta[^>]+content=\"([^\"]*)\"[^>]+property=\"$prop\"").find(html))
            ?.groupValues?.get(1)?.let(::unescapeXml)?.takeIf { it.isNotBlank() }

    fun unescapeXml(s: String) = s.replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
        .replace("&quot;", "\"").replace("&#39;", "'").replace("&apos;", "'")
        .replace(Regex("&#(\\d+);")) { it.groupValues[1].toInt().toChar().toString() }

    /** 초 → "8:31" */
    fun mmss(sec: Float): String {
        val s = sec.toInt().coerceAtLeast(0)
        return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%d:%02d".format(s / 60, s % 60)
    }

    /** "8:31" / "1:02:03" / "90" → 초 */
    fun parseTime(t: String): Float? {
        val parts = t.trim().split(":").map { it.trim().toFloatOrNull() ?: return null }
        return when (parts.size) {
            1 -> parts[0]
            2 -> parts[0] * 60 + parts[1]
            3 -> parts[0] * 3600 + parts[1] * 60 + parts[2]
            else -> null
        }
    }
}
